const fs = require('fs');
const path = require('path');

const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} = require('@firebase/rules-unit-testing');

const {
  Timestamp,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  or,
  arrayUnion,
  arrayRemove,
  writeBatch,
  runTransaction
} = require('firebase/firestore');

let env;

const db = (uid) =>
  (uid
    ? env.authenticatedContext(uid)
    : env.unauthenticatedContext()
  ).firestore();

const rules = (file) =>
  fs.readFileSync(path.join(__dirname, '../..', file), 'utf8');

async function setEventEndAt(date) {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const d = ctx.firestore();

    await updateDoc(doc(d, 'events/e1'), {
      endAt: Timestamp.fromDate(date)
    });
  });
}

async function setEventEnded() {
  await setEventEndAt(new Date(Date.now() - 60_000));
}

async function setEventNotEnded() {
  await setEventEndAt(new Date(Date.now() + 60 * 60 * 1000));
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-collage',
    firestore: {
      rules: rules('firestore.rules'),
      host: '127.0.0.1',
      port: 8080
    }
  });
});

after(() => env.cleanup());

// Event e1: hosted by "host", with one guest "guest"
// and one existing photo uploaded by "guest".
beforeEach(async () => {
  await env.clearFirestore();

  await env.withSecurityRulesDisabled(async (ctx) => {
    const d = ctx.firestore();

    await setDoc(doc(d, 'events/e1'), {
      id: 'e1',
      name: 'Wedding',
      hostId: 'host',
      guestIds: ['guest'],
      code: '123456',
      status: 'Live',
      photoCount: 5,
      startAt: Timestamp.fromDate(
        new Date(Date.now() - 60 * 60 * 1000)
      ),
      endAt: Timestamp.fromDate(
      new Date(Date.now() + 60 * 60 * 1000)
      )
    });

    await setDoc(doc(d, 'eventCodes/123456'), {
      eventId: 'e1'
    });

    await setDoc(doc(d, 'events/e1/photos/p1'), {
      id: 'p1',
      downloadUrl: 'x',
      uploaderId: 'guest',
      countsTowardAllowance: true
    });

    await setDoc(doc(d, 'events/e1/photoUsage/guest'), {
      usedCount: 1,
      lastPhotoId: 'p1'
    });
  });
});

describe('events', () => {
  it('signed-out user cannot read', () =>
    assertFails(getDoc(doc(db(null), 'events/e1'))));

  it('stranger cannot read', () =>
    assertFails(getDoc(doc(db('stranger'), 'events/e1'))));

  it('host can read', () =>
    assertSucceeds(getDoc(doc(db('host'), 'events/e1'))));

  it('guest can read', () =>
    assertSucceeds(getDoc(doc(db('guest'), 'events/e1'))));

  it('nobody can list every event', () =>
    assertFails(getDocs(collection(db('guest'), 'events'))));

  it('stranger cannot search events by code', () =>
    assertFails(
      getDocs(
        query(
          collection(db('stranger'), 'events'),
          where('code', '==', '123456')
        )
      )
    ));

  it('"my events" query works', () => {
    const q = query(
      collection(db('guest'), 'events'),
      or(
        where('hostId', '==', 'guest'),
        where('guestIds', 'array-contains', 'guest')
      )
    );

    return assertSucceeds(getDocs(q));
  });

  it('guest cannot edit event', () =>
    assertFails(
      updateDoc(doc(db('guest'), 'events/e1'), {
        name: 'hacked'
      })
    ));

  it('host can edit event', () =>
    assertSucceeds(
      updateDoc(doc(db('host'), 'events/e1'), {
        status: 'Developing'
      })
    ));

  it('host cannot change hostId', () =>
    assertFails(
      updateDoc(doc(db('host'), 'events/e1'), {
        hostId: 'x'
      })
    ));

  it('host cannot change code', () =>
    assertFails(
      updateDoc(doc(db('host'), 'events/e1'), {
        code: '000000'
      })
    ));

  it('guest cannot delete', () =>
    assertFails(deleteDoc(doc(db('guest'), 'events/e1'))));

  it('host can delete', () =>
    assertSucceeds(deleteDoc(doc(db('host'), 'events/e1'))));
});

describe('joining', () => {
  it('signed-out user cannot look up a code', () =>
    assertFails(getDoc(doc(db(null), 'eventCodes/123456'))));

  it('signed-in user can look up a code', () =>
    assertSucceeds(getDoc(doc(db('stranger'), 'eventCodes/123456'))));

  it('cannot list codes', () =>
    assertFails(getDocs(collection(db('stranger'), 'eventCodes'))));

  it('cannot change a code doc', () =>
    assertFails(
      setDoc(doc(db('host'), 'eventCodes/123456'), {
        eventId: 'other'
      })
    ));

  it('can add self to guestIds', () =>
    assertSucceeds(
      updateDoc(doc(db('stranger'), 'events/e1'), {
        guestIds: arrayUnion('stranger')
      })
    ));

  it('cannot add someone else', () =>
    assertFails(
      updateDoc(doc(db('stranger'), 'events/e1'), {
        guestIds: arrayUnion('other')
      })
    ));

  it('cannot replace the guest list', () =>
    assertFails(
      updateDoc(doc(db('stranger'), 'events/e1'), {
        guestIds: ['stranger']
      })
    ));

  it('cannot change other fields while joining', () =>
    assertFails(
      updateDoc(doc(db('stranger'), 'events/e1'), {
        guestIds: arrayUnion('stranger'),
        name: 'x'
      })
    ));

  it('guest cannot join twice', () =>
    assertFails(
      updateDoc(doc(db('guest'), 'events/e1'), {
        guestIds: arrayUnion('guest')
      })
    ));

  it('host cannot join own event', () =>
    assertFails(
      updateDoc(doc(db('host'), 'events/e1'), {
        guestIds: arrayUnion('host')
      })
    ));

  it('guest cannot remove guests', () =>
    assertFails(
      updateDoc(doc(db('guest'), 'events/e1'), {
        guestIds: arrayRemove('guest')
      })
    ));
});

describe('creating events', () => {
  const create = (uid, hostId, code, id = 'e2') => {
    const d = db(uid);

    return writeBatch(d)
      .set(doc(d, `events/${id}`), {
        id,
        name: 'Party',
        hostId,
        guestIds: [],
        code,
        status: 'Live'
      })
      .set(doc(d, `eventCodes/${code}`), {
        eventId: id
      })
      .commit();
  };

  it('can create as self', () =>
    assertSucceeds(create('alice', 'alice', '999999')));

  it('signed-out user cannot create', () =>
    assertFails(create(null, 'alice', '999999')));

  it('cannot create as someone else', () =>
    assertFails(create('alice', 'bob', '999999')));

  it('cannot take an existing code', () =>
    assertFails(create('alice', 'alice', '123456')));

  it('cannot create without a code doc', () =>
    assertFails(
      setDoc(doc(db('alice'), 'events/e3'), {
        id: 'e3',
        hostId: 'alice',
        guestIds: [],
        code: '555555'
      })
    ));

  it('cannot create with guests already added', () => {
    const d = db('alice');

    return assertFails(
      writeBatch(d)
        .set(doc(d, 'events/e4'), {
          id: 'e4',
          hostId: 'alice',
          guestIds: ['bob'],
          code: '444444'
        })
        .set(doc(d, 'eventCodes/444444'), {
          eventId: 'e4'
        })
        .commit()
    );
  });
});

describe('photos', () => {
  const p = (uid, id = 'p2') =>
    doc(db(uid), `events/e1/photos/${id}`);

  // Attempts a complete atomic upload.
  // The caller can supply a different uploaderId to test impersonation.
  async function uploadPhoto(uid, uploaderId, photoId = 'p2') {
    const d = db(uid);

    const photoRef = doc(d, `events/e1/photos/${photoId}`);
    const usageRef = doc(d, `events/e1/photoUsage/${uid}`);

    return runTransaction(d, async (transaction) => {
      const usageSnapshot = await transaction.get(usageRef);

      const usedCount = usageSnapshot.exists()
        ? usageSnapshot.data().usedCount
        : 0;

      transaction.set(photoRef, {
        id: photoId,
        downloadUrl: 'y',
        uploaderId,
        countsTowardAllowance: true
      });

      transaction.set(usageRef, {
        usedCount: usedCount + 1,
        lastPhotoId: photoId
      });
    });
  }

  async function removePhoto(uid, photoId) {
    const d = db(uid);

    const photoRef = doc(d, `events/e1/photos/${photoId}`);
    const usageRef = doc(d, 'events/e1/photoUsage/guest');

    return runTransaction(d, async (transaction) => {
      const photoSnapshot = await transaction.get(photoRef);
      const usageSnapshot = await transaction.get(usageRef);

      const usedCount = usageSnapshot.data().usedCount;

      transaction.set(usageRef, {
        usedCount: usedCount - 1,
        lastPhotoId: photoId
      });

      transaction.delete(photoRef);
    });
  }

  it('stranger cannot read photos after the event ends', async () => {
    await setEventEnded();

    await assertFails(
      getDocs(collection(db('stranger'), 'events/e1/photos'))
    );
  });

  it('stranger cannot read a single photo after the event ends', async () => {
    await setEventEnded();

    await assertFails(
      getDoc(doc(db('stranger'), 'events/e1/photos/p1'))
    );
  });

  it('guest cannot read photos before the event ends', () =>
    assertFails(
      getDocs(collection(db('guest'), 'events/e1/photos'))
    ));

  it('host cannot read photos before the event ends', () =>
    assertFails(
      getDocs(collection(db('host'), 'events/e1/photos'))
    ));

  it('guest can query own photos before the event ends', () =>
    assertSucceeds(getDocs(query(
      collection(db('guest'), 'events/e1/photos'),
      where('uploaderId', '==', 'guest')
    ))));

  it('guest can read own photo directly before the event ends', () =>
    assertSucceeds(getDoc(p('guest', 'p1'))));

  it('host cannot read a guest photo before the event ends', () =>
    assertFails(getDoc(p('host', 'p1'))));

  it('guest cannot query another uploader before the event ends', () =>
    assertFails(getDocs(query(
      collection(db('guest'), 'events/e1/photos'),
      where('uploaderId', '==', 'host')
    ))));

  it('guest can read photos after the event ends', async () => {
    await setEventEnded();

    await assertSucceeds(
      getDocs(collection(db('guest'), 'events/e1/photos'))
    );
  });

  it('host can read photos after the event ends', async () => {
    await setEventEnded();

    await assertSucceeds(
      getDocs(collection(db('host'), 'events/e1/photos'))
    );
  });

  it('guest can upload as self', () =>
    assertSucceeds(uploadPhoto('guest', 'guest')));

  it('guest cannot upload as someone else', () =>
    assertFails(uploadPhoto('guest', 'host')));

  it('stranger cannot upload', () =>
    assertFails(uploadPhoto('stranger', 'stranger')));

  it('cannot edit a photo', () =>
    assertFails(
      updateDoc(p('guest', 'p1'), {
        downloadUrl: 'z'
      })
    ));

  it('host can delete a photo after reveal without refunding its uploader', async () => {
    await setEventEnded();

    await assertSucceeds(deleteDoc(p('host', 'p1')));
    const usage = await getDoc(doc(db('host'), 'events/e1/photoUsage/guest'));
    if (usage.data().usedCount !== 1) throw new Error('Closed event refunded a slot');
  });

  it('uploader can delete own photo and receive a refund before event end', async () => {
    await assertSucceeds(removePhoto('guest', 'p1'));
    const usage = await getDoc(doc(db('guest'), 'events/e1/photoUsage/guest'));
    if (usage.data().usedCount !== 0) throw new Error('Slot was not refunded');
  });

  it('guest cannot remove photos after event end', async () => {
    await setEventEnded();
    await assertFails(deleteDoc(p('guest', 'p1')));
    await assertFails(removePhoto('guest', 'p1'));
  });

  it('host cannot refund slots after event end', async () => {
    await setEventEnded();
    await assertFails(removePhoto('host', 'p1'));
  });

  it('host cannot remove another uploader photo before event end', () =>
    assertFails(deleteDoc(p('host', 'p1'))));

  it('counted photo cannot be removed before event end without a refund', () =>
    assertFails(deleteDoc(p('guest', 'p1'))));

  it('refund requires removing the referenced photo', () =>
    assertFails(setDoc(doc(db('guest'), 'events/e1/photoUsage/guest'), {
      usedCount: 0,
      lastPhotoId: 'p1'
    })));

  it('can reuse a slot after removing own photo', async () => {
    await removePhoto('guest', 'p1');
    await assertSucceeds(uploadPhoto('guest', 'guest'));
  });

  it('guest cannot upload after the event ends', async () => {
    await setEventEnded();

    await assertFails(uploadPhoto('guest', 'guest'));
  });
});
