import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { Timestamp, deleteDoc, doc, getDoc, getDocs, collection, setDoc, updateDoc, writeBatch } from 'firebase/firestore';

const ROOM = 'room1';
const CODE = 'ABC123';
const inDays = (days) => Timestamp.fromMillis(Date.now() + days * 86_400_000);

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-incadent',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(() => env.cleanup());

beforeEach(() => env.clearFirestore());

const db = (uid) => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).firestore();

// seeds without rules: rights, a room owned by `owner` with the given members
async function seed({ rights = {}, members = [], notes = {} } = {}) {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    for (const [uid, flags] of Object.entries(rights)) await setDoc(doc(admin, 'entitlements', uid), flags);
    if (members.length) {
      await setDoc(doc(admin, 'rooms', ROOM), {
        ownerUid: 'owner',
        code: CODE,
        codeExpiresAt: inDays(7),
        memberCount: members.length,
      });
      for (const m of members) await setDoc(doc(admin, 'rooms', ROOM, 'members', m.uid), m);
      await setDoc(doc(admin, 'codes', CODE), { roomId: ROOM, expiresAt: inDays(7) });
    }
    for (const [key, note] of Object.entries(notes)) await setDoc(doc(admin, 'rooms', ROOM, 'notes', key), note);
  });
}

function createRoomBatch(uid, room = {}) {
  const store = db(uid);
  const batch = writeBatch(store);
  batch.set(doc(store, 'rooms', 'new'), { ownerUid: uid, code: 'NEW111', codeExpiresAt: inDays(7), memberCount: 1, ...room });
  batch.set(doc(store, 'rooms', 'new', 'members', uid), { name: 'A', code: 'NEW111' });
  return batch;
}

describe('entitlements', () => {
  test('the client cannot write its own rights', async () => {
    await assertFails(setDoc(doc(db('alice'), 'entitlements', 'alice'), { sync: true }));
  });

  test('an account reads only its own rights', async () => {
    await seed({ rights: { alice: { sync: true }, bob: { sync: true } } });
    await assertSucceeds(getDoc(doc(db('alice'), 'entitlements', 'alice')));
    await assertFails(getDoc(doc(db('alice'), 'entitlements', 'bob')));
    await assertFails(getDoc(doc(db(null), 'entitlements', 'alice')));
  });
});

describe('users', () => {
  test('only the account itself reads and writes its data', async () => {
    await assertSucceeds(setDoc(doc(db('alice'), 'users', 'alice', 'sheets', 'c1'), { hp: 3 }));
    await assertSucceeds(getDoc(doc(db('alice'), 'users', 'alice', 'sheets', 'c1')));
    await assertFails(getDoc(doc(db('bob'), 'users', 'alice', 'sheets', 'c1')));
    await assertFails(setDoc(doc(db('bob'), 'users', 'alice'), { name: 'x' }));
    await assertFails(getDoc(doc(db(null), 'users', 'alice')));
  });

  test('an own campaign and what it holds are the account\'s alone', async () => {
    await assertSucceeds(setDoc(doc(db('alice'), 'users', 'alice', 'campaigns', 'c1'), { name: 'Sea' }));
    await assertSucceeds(setDoc(doc(db('alice'), 'users', 'alice', 'campaigns', 'c1', 'notes', 'e1'), { body: 'x' }));
    await assertFails(getDoc(doc(db('bob'), 'users', 'alice', 'campaigns', 'c1')));
    await assertFails(getDoc(doc(db('bob'), 'users', 'alice', 'campaigns', 'c1', 'notes', 'e1')));
    await assertFails(setDoc(doc(db('bob'), 'users', 'alice', 'campaigns', 'c1', 'notes', 'e2'), { body: 'y' }));
  });

  test('the sheet in a room is the account\'s alone, a room member cannot read it', async () => {
    const sheet = doc(db('alice'), 'users', 'alice', 'sheets', 'r1', 'character_sheet', 's1');
    await assertSucceeds(setDoc(sheet, { coin_gold: 5 }));
    await assertFails(getDoc(doc(db('bob'), 'users', 'alice', 'sheets', 'r1', 'character_sheet', 's1')));
    await assertFails(setDoc(doc(db('bob'), 'users', 'alice', 'sheets', 'r1', 'character_sheet', 's2'), { coin_gold: 1 }));
  });
});

describe('room creation', () => {
  test('without the sync flag a room cannot be created', async () => {
    await assertFails(createRoomBatch('alice').commit());
    await seed({ rights: { alice: { sync: false, pro: true } } });
    await assertFails(createRoomBatch('alice').commit());
  });

  test('with the sync flag the owner creates the room with themself as member', async () => {
    await seed({ rights: { alice: { sync: true } } });
    await assertSucceeds(createRoomBatch('alice').commit());
  });

  test('a room for someone else or with a code longer than 7 days is refused', async () => {
    await seed({ rights: { alice: { sync: true } } });
    const store = db('alice');
    const forBob = writeBatch(store);
    forBob.set(doc(store, 'rooms', 'new'), { ownerUid: 'bob', code: 'X', codeExpiresAt: inDays(7), memberCount: 1 });
    forBob.set(doc(store, 'rooms', 'new', 'members', 'alice'), { name: 'A' });
    await assertFails(forBob.commit());
    await assertFails(createRoomBatch('alice', { codeExpiresAt: inDays(8) }).commit());
  });
});

describe('room access', () => {
  const members = [{ uid: 'owner', name: 'O' }, { uid: 'bob', name: 'B', code: CODE }];

  test('only members read the room and its records', async () => {
    await seed({ members });
    await assertSucceeds(getDoc(doc(db('bob'), 'rooms', ROOM)));
    await assertSucceeds(setDoc(doc(db('bob'), 'rooms', ROOM, 'npcs', 'k1'), { name: 'Strahd' }));
    await assertFails(getDoc(doc(db('eve'), 'rooms', ROOM)));
    await assertFails(getDoc(doc(db('eve'), 'rooms', ROOM, 'npcs', 'k1')));
    await assertFails(setDoc(doc(db('eve'), 'rooms', ROOM, 'npcs', 'k2'), { name: 'x' }));
  });

  test('a code is looked up directly but never listed', async () => {
    await seed({ members });
    await assertSucceeds(getDoc(doc(db('eve'), 'codes', CODE)));
    await assertFails(getDocs(collection(db('eve'), 'codes')));
  });

  test('the owner of another room cannot take over a live code', async () => {
    await seed({ members });
    await env.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'rooms', 'mallory'), { ownerUid: 'mal', code: CODE, codeExpiresAt: inDays(7), memberCount: 1 }));
    await assertFails(setDoc(doc(db('mal'), 'codes', CODE), { roomId: 'mallory', expiresAt: inDays(7) }));
  });

  test('the owner publishes the own code of the room only', async () => {
    await seed({ members });
    await env.withSecurityRulesDisabled((ctx) => deleteDoc(doc(ctx.firestore(), 'codes', CODE)));
    await assertFails(setDoc(doc(db('owner'), 'codes', 'OTHER1'), { roomId: ROOM, expiresAt: inDays(7) }));
    await assertSucceeds(setDoc(doc(db('owner'), 'codes', CODE), { roomId: ROOM, expiresAt: inDays(7) }));
  });

  test('a code of a deleted room can be cleared', async () => {
    await seed({ members });
    await env.withSecurityRulesDisabled((ctx) => deleteDoc(doc(ctx.firestore(), 'rooms', ROOM)));
    await assertSucceeds(deleteDoc(doc(db('eve'), 'codes', CODE)));
  });

  test('joining with the live code adds one member', async () => {
    await seed({ members });
    const store = db('eve');
    const batch = writeBatch(store);
    batch.set(doc(store, 'rooms', ROOM, 'members', 'eve'), { name: 'E', code: CODE });
    batch.update(doc(store, 'rooms', ROOM), { memberCount: 3 });
    await assertSucceeds(batch.commit());
  });

  test('a wrong or expired code does not let anyone in', async () => {
    await seed({ members });
    await assertFails(setDoc(doc(db('eve'), 'rooms', ROOM, 'members', 'eve'), { name: 'E', code: 'WRONG1' }));
    await env.withSecurityRulesDisabled((ctx) =>
      updateDoc(doc(ctx.firestore(), 'rooms', ROOM), { codeExpiresAt: Timestamp.fromMillis(Date.now() - 1000) }));
    await assertFails(setDoc(doc(db('eve'), 'rooms', ROOM, 'members', 'eve'), { name: 'E', code: CODE }));
  });

  test('joining without raising the count is refused', async () => {
    await seed({ members });
    await assertFails(setDoc(doc(db('eve'), 'rooms', ROOM, 'members', 'eve'), { name: 'E', code: CODE }));
  });

  test('leaving or removing without lowering the count is refused', async () => {
    await seed({ members });
    await assertFails(deleteDoc(doc(db('bob'), 'rooms', ROOM, 'members', 'bob')));
    await assertFails(deleteDoc(doc(db('owner'), 'rooms', ROOM, 'members', 'bob')));
  });

  test('a ninth member is refused', async () => {
    await seed({ members: Array.from({ length: 8 }, (_, i) => ({ uid: i ? `m${i}` : 'owner', name: 'M' })) });
    const store = db('eve');
    const batch = writeBatch(store);
    batch.set(doc(store, 'rooms', ROOM, 'members', 'eve'), { name: 'E', code: CODE });
    batch.update(doc(store, 'rooms', ROOM), { memberCount: 9 });
    await assertFails(batch.commit());
  });

  test('only the owner deletes the room resets the code or removes a member', async () => {
    await seed({ members });
    await assertFails(deleteDoc(doc(db('bob'), 'rooms', ROOM)));
    await assertFails(updateDoc(doc(db('bob'), 'rooms', ROOM), { code: 'NEW222', codeExpiresAt: inDays(7) }));
    await assertFails(deleteDoc(doc(db('bob'), 'rooms', ROOM, 'members', 'owner')));
    await assertSucceeds(updateDoc(doc(db('owner'), 'rooms', ROOM), { code: 'NEW222', codeExpiresAt: inDays(7) }));
    const owner = db('owner');
    const kick = writeBatch(owner);
    kick.delete(doc(owner, 'rooms', ROOM, 'members', 'bob'));
    kick.update(doc(owner, 'rooms', ROOM), { memberCount: 1 });
    await assertSucceeds(kick.commit());
    await assertSucceeds(deleteDoc(doc(db('owner'), 'rooms', ROOM)));
  });

  // the batches the app commits from the room sheet
  test('leaving keeps the member in the list of those who left', async () => {
    await seed({ members });
    const store = db('bob');
    const batch = writeBatch(store);
    batch.set(doc(store, 'rooms', ROOM, 'former', 'bob'), { name: 'B' });
    batch.delete(doc(store, 'rooms', ROOM, 'members', 'bob'));
    batch.update(doc(store, 'rooms', ROOM), { memberCount: 1 });
    await assertSucceeds(batch.commit());
    await assertFails(setDoc(doc(db('bob'), 'rooms', ROOM, 'former', 'bob'), { name: 'back' }));
  });

  test('the owner swaps the code and the old one is gone', async () => {
    await seed({ members });
    const store = db('owner');
    const batch = writeBatch(store);
    batch.update(doc(store, 'rooms', ROOM), { code: 'NEW333', codeExpiresAt: inDays(7) });
    batch.set(doc(store, 'codes', 'NEW333'), { roomId: ROOM, expiresAt: inDays(7) });
    batch.delete(doc(store, 'codes', CODE));
    await assertSucceeds(batch.commit());
  });

  test('the owner deletes the room with its records members and code', async () => {
    await seed({ members, notes: { n1: { authorUid: 'bob', text: 'b' } } });
    const store = db('owner');
    const records = writeBatch(store);
    await setDoc(doc(store, 'rooms', ROOM, 'former', 'cat'), { name: 'C' });
    records.delete(doc(store, 'rooms', ROOM, 'notes', 'n1'));
    records.delete(doc(store, 'rooms', ROOM, 'former', 'cat'));
    await assertSucceeds(records.commit());
    const batch = writeBatch(store);
    for (const uid of ['owner', 'bob']) batch.delete(doc(store, 'rooms', ROOM, 'members', uid));
    batch.delete(doc(store, 'codes', CODE));
    batch.delete(doc(store, 'rooms', ROOM));
    await assertSucceeds(batch.commit());
  });

  // the app keeps the room marked as deleted so members can tell it from being removed
  test('the owner marks the room deleted and its members still read the mark', async () => {
    await seed({ members });
    const store = db('owner');
    const batch = writeBatch(store);
    batch.update(doc(store, 'rooms', ROOM), {
      deletedAt: Timestamp.now(),
      purgeAt: inDays(30),
      code: '',
      codeExpiresAt: Timestamp.fromMillis(0),
    });
    batch.delete(doc(store, 'codes', CODE));
    await assertSucceeds(batch.commit());
    const room = await assertSucceeds(getDoc(doc(db('bob'), 'rooms', ROOM)));
    if (!room.data().deletedAt) throw new Error('the mark is not readable');
    await assertFails(updateDoc(doc(db('bob'), 'rooms', ROOM), { deletedAt: null }));
  });

  // a deleted room stays as a backup, the owner stamps the purge date and nobody writes into it any more
  async function deletedRoom() {
    await seed({ members, notes: { n1: { authorUid: 'bob', text: 'b' } } });
    await env.withSecurityRulesDisabled(async (ctx) => {
      const admin = ctx.firestore();
      await setDoc(doc(admin, 'rooms', ROOM, 'npcs', 'k1'), { name: 'Bob' });
      await setDoc(doc(admin, 'rooms', ROOM, 'former', 'cat'), { name: 'C' });
      await updateDoc(doc(admin, 'rooms', ROOM), { deletedAt: Timestamp.now(), code: '' });
    });
  }

  test('the owner stamps the purge date on every document of a deleted room', async () => {
    await deletedRoom();
    const store = db('owner');
    const batch = writeBatch(store);
    for (const path of [['members', 'bob'], ['members', 'owner'], ['notes', 'n1'], ['npcs', 'k1'], ['former', 'cat']]) {
      batch.update(doc(store, 'rooms', ROOM, ...path), { purgeAt: inDays(30) });
    }
    await assertSucceeds(batch.commit());
    await assertFails(updateDoc(doc(store, 'rooms', ROOM, 'members', 'bob'), { name: 'X', purgeAt: inDays(30) }));
    await assertFails(updateDoc(doc(store, 'rooms', ROOM, 'notes', 'n1'), { text: 'x' }));
    await assertFails(updateDoc(doc(db('bob'), 'rooms', ROOM, 'npcs', 'k1'), { purgeAt: inDays(1) }));
  });

  test('nobody writes into a deleted room', async () => {
    await deletedRoom();
    const bob = db('bob');
    await assertFails(setDoc(doc(bob, 'rooms', ROOM, 'npcs', 'k2'), { name: 'Ann' }));
    await assertFails(updateDoc(doc(bob, 'rooms', ROOM, 'npcs', 'k1'), { name: 'Ann' }));
    await assertFails(deleteDoc(doc(bob, 'rooms', ROOM, 'npcs', 'k1')));
    await assertFails(setDoc(doc(bob, 'rooms', ROOM, 'notes', 'n2'), { authorUid: 'bob', text: 'late' }));
    await assertFails(updateDoc(doc(bob, 'rooms', ROOM, 'notes', 'n1'), { authorUid: 'bob', text: 'late' }));
    await assertSucceeds(getDoc(doc(bob, 'rooms', ROOM, 'npcs', 'k1')));
  });

  test('a member back in the room reads and clears the own trace of leaving', async () => {
    await seed({ members });
    await env.withSecurityRulesDisabled(async (ctx) => {
      await setDoc(doc(ctx.firestore(), 'rooms', ROOM, 'former', 'bob'), { name: 'B', characterKey: 'mira' });
    });
    await assertSucceeds(getDoc(doc(db('bob'), 'rooms', ROOM, 'former', 'bob')));
    await assertSucceeds(deleteDoc(doc(db('bob'), 'rooms', ROOM, 'former', 'bob')));
    await assertFails(getDoc(doc(db('eve'), 'rooms', ROOM, 'former', 'bob')));
  });

  // why the app checks the room of a code before it deletes it
  test('a code another room has taken cannot be deleted', async () => {
    await seed({ members });
    await env.withSecurityRulesDisabled(async (ctx) => {
      const admin = ctx.firestore();
      await setDoc(doc(admin, 'rooms', 'other'), { ownerUid: 'eve', code: CODE, codeExpiresAt: inDays(7), memberCount: 1 });
      await setDoc(doc(admin, 'codes', CODE), { roomId: 'other', expiresAt: inDays(7) });
    });
    await assertFails(deleteDoc(doc(db('owner'), 'codes', CODE)));
  });

  test('the owner cannot hand the room over', async () => {
    await seed({ members });
    await assertFails(updateDoc(doc(db('owner'), 'rooms', ROOM), { ownerUid: 'bob' }));
  });

  test('a member leaves on their own', async () => {
    await seed({ members });
    const store = db('bob');
    const batch = writeBatch(store);
    batch.delete(doc(store, 'rooms', ROOM, 'members', 'bob'));
    batch.update(doc(store, 'rooms', ROOM), { memberCount: 1 });
    await assertSucceeds(batch.commit());
  });
});

describe('notes', () => {
  const members = [
    { uid: 'owner', name: 'O' },
    { uid: 'bob', name: 'B', code: CODE, allowEdits: false },
    { uid: 'cat', name: 'C', code: CODE, allowEdits: true },
  ];
  const notes = { n1: { authorUid: 'bob', text: 'b' }, n2: { authorUid: 'cat', text: 'c' } };

  test('a member writes notes only as themself', async () => {
    await seed({ members });
    await assertSucceeds(setDoc(doc(db('bob'), 'rooms', ROOM, 'notes', 'x'), { authorUid: 'bob', text: 't' }));
    await assertFails(setDoc(doc(db('bob'), 'rooms', ROOM, 'notes', 'y'), { authorUid: 'cat', text: 't' }));
  });

  test('editing another note needs the permission of its author', async () => {
    await seed({ members, notes });
    await assertFails(updateDoc(doc(db('cat'), 'rooms', ROOM, 'notes', 'n1'), { text: 'edited' }));
    await assertSucceeds(updateDoc(doc(db('bob'), 'rooms', ROOM, 'notes', 'n2'), { text: 'edited' }));
    await assertFails(updateDoc(doc(db('bob'), 'rooms', ROOM, 'notes', 'n2'), { authorUid: 'bob' }));
  });

  test('a note is deleted by its author or the owner only', async () => {
    await seed({ members, notes });
    await assertFails(deleteDoc(doc(db('cat'), 'rooms', ROOM, 'notes', 'n1')));
    await assertSucceeds(deleteDoc(doc(db('bob'), 'rooms', ROOM, 'notes', 'n1')));
    await assertSucceeds(deleteDoc(doc(db('owner'), 'rooms', ROOM, 'notes', 'n2')));
  });
});
