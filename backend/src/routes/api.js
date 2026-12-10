import { Router } from 'express';
import { UserProgress } from '../models/UserProgress.js';
import { Submission } from '../models/Submission.js';
import { Reel } from '../models/Reel.js';

const router = Router();

async function computeStreak(userId) {
  const subs = await Submission.find({ userId }).select('createdAt').lean();
  if (subs.length === 0) return 0;

  const days = new Set(
    subs.map((s) => new Date(s.createdAt).toISOString().slice(0, 10))
  );
  const today = new Date();
  let streak = 0;
  let offset = days.has(today.toISOString().slice(0, 10)) ? 0 : 1;

  while (true) {
    const d = new Date(today);
    d.setUTCDate(d.getUTCDate() - offset);
    if (!days.has(d.toISOString().slice(0, 10))) break;
    streak++;
    offset++;
  }
  return streak;
}

router.get('/health', (_req, res) => {
  res.json({ ok: true, service: 'leetlingo-backend', timestamp: new Date().toISOString() });
});

router.get('/progress/:userId', async (req, res) => {
  try {
    const [progress, streak] = await Promise.all([
      UserProgress.findOne({ userId: req.params.userId }).lean(),
      computeStreak(req.params.userId),
    ]);
    if (!progress) {
      return res.json({
        userId: req.params.userId,
        displayName: req.params.userId,
        xp: 0,
        streak,
        hearts: 5,
        completedProblems: [],
      });
    }
    return res.json({ ...progress, streak });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/progress/:userId/sync', async (req, res) => {
  try {
    const { displayName, phone, xp, streak, hearts, completedProblems } = req.body;
    const update = {};
    if (displayName !== undefined) update.displayName = displayName;
    if (phone !== undefined) update.phone = phone;
    if (xp !== undefined) update.xp = xp;
    if (streak !== undefined) update.streak = streak;
    if (hearts !== undefined) update.hearts = hearts;
    if (Array.isArray(completedProblems)) {
      update.$addToSet = { completedProblems: { $each: completedProblems } };
    }

    const { $addToSet, ...setFields } = update;
    const queryUpdate = {};
    if (Object.keys(setFields).length > 0) queryUpdate.$set = setFields;
    if ($addToSet) queryUpdate.$addToSet = $addToSet;

    const progress = await UserProgress.findOneAndUpdate(
      { userId: req.params.userId },
      queryUpdate,
      { new: true, upsert: true }
    );
    return res.json(progress);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/submissions/:userId', async (req, res) => {
  try {
    const submissions = await Submission.find({ userId: req.params.userId })
      .sort({ createdAt: -1 })
      .limit(50);
    return res.json(submissions);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/submissions', async (req, res) => {
  try {
    const { userId, problemSlug, problemTitle, difficulty, pattern, status, source, notes } =
      req.body;
    if (!userId || !problemSlug || !problemTitle) {
      return res.status(400).json({ error: 'userId, problemSlug, and problemTitle are required' });
    }

    const submission = await Submission.create({
      userId,
      problemSlug,
      problemTitle,
      difficulty: difficulty || 'Unknown',
      pattern: pattern || 'General',
      status: status || 'Accepted',
      source: source || 'extension',
      notes: notes || '',
    });

    await UserProgress.findOneAndUpdate(
      { userId },
      {
        $inc: { xp: 25 },
        $addToSet: { completedProblems: problemSlug },
      },
      { upsert: true }
    );

    return res.status(201).json(submission);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/leaderboard', async (_req, res) => {
  try {
    const top = await UserProgress.find({})
      .sort({ xp: -1 })
      .limit(20)
      .select('userId displayName xp streak completedProblems');
    return res.json(top);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/reels', async (_req, res) => {
  try {
    const reels = await Reel.find({}).sort({ createdAt: -1 }).limit(100);
    return res.json(reels);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/reels', async (req, res) => {
  try {
    const items = Array.isArray(req.body) ? req.body : [req.body];
    const valid = items.filter((r) => r?.id && r?.title);
    if (valid.length === 0) {
      return res.status(400).json({ error: 'id and title are required' });
    }
    const ops = valid.map((reel) => ({
      updateOne: {
        filter: { id: reel.id },
        update: { $setOnInsert: reel },
        upsert: true,
      },
    }));
    const result = await Reel.bulkWrite(ops, { ordered: false });
    const inserted = result.upsertedCount || 0;
    const skipped = valid.length - inserted;
    return res.status(201).json({ ok: true, inserted, skipped, total: valid.length });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/concepts', async (_req, res) => {
  try {
    const concepts = await UserProgress.db.collection('concepts').find({}).toArray();
    return res.json(concepts);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/concepts', async (req, res) => {
  try {
    const items = Array.isArray(req.body) ? req.body : [req.body];
    for (const item of items) {
      if (!item?.id) continue;
      await UserProgress.db
        .collection('concepts')
        .updateOne({ id: item.id }, { $set: item }, { upsert: true });
    }
    return res.status(201).json({ ok: true, count: items.length });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/weaknesses/:userId', async (req, res) => {
  try {
    const userId = req.params.userId;
    const [bails, subs] = await Promise.all([
      UserProgress.db.collection('bails').find({ userId }).toArray(),
      Submission.find({ userId }).lean(),
    ]);

    const topicMap = new Map();
    for (const b of bails) {
      const name = b.topic || 'General';
      const entry = topicMap.get(name) || { name, attempted: 0, won: 0 };
      entry.attempted += 1;
      topicMap.set(name, entry);
    }
    for (const s of subs) {
      const name = s.pattern || 'General';
      if (!topicMap.has(name)) continue;
      const entry = topicMap.get(name);
      entry.attempted += 1;
      entry.won += 1;
    }

    const topics = Array.from(topicMap.values())
      .map((t) => {
        const masteryScore = t.attempted > 0 ? Math.round((t.won / t.attempted) * 100) : 0;
        return { ...t, masteryScore, isBiggestBleed: false };
      })
      .sort((a, b) => a.masteryScore - b.masteryScore);

    if (topics.length > 0) topics[0].isBiggestBleed = true;

    const summary =
      topics.length === 0
        ? "Tap 'I don't know yet' on any Reel to track weak topics here."
        : `Biggest bleed: ${topics[0].name} (${topics[0].masteryScore}% mastery across ${topics[0].attempted} attempts).`;

    return res.json({ topics, summary });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/bail', async (req, res) => {
  try {
    const { userId, problemSlug, problemTitle, topic } = req.body;
    if (!userId || !topic) {
      return res.status(400).json({ error: 'userId and topic are required' });
    }
    await UserProgress.db.collection('bails').insertOne({
      userId,
      problemSlug: problemSlug || '',
      problemTitle: problemTitle || '',
      topic,
      createdAt: new Date(),
    });
    return res.status(201).json({ ok: true });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/weaknesses', async (_req, res) => {
  try {
    const doc = await UserProgress.db.collection('weaknesses').findOne({ _id: 'default' });
    return res.json(doc || { topics: [], summary: '' });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/weaknesses', async (req, res) => {
  try {
    await UserProgress.db
      .collection('weaknesses')
      .updateOne({ _id: 'default' }, { $set: req.body }, { upsert: true });
    return res.status(201).json({ ok: true });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/open-on-laptop', async (req, res) => {
  try {
    const { userId, leetCodeSlug, problemTitle } = req.body;
    if (!userId || !leetCodeSlug) {
      return res.status(400).json({ error: 'userId and leetCodeSlug are required' });
    }
    await UserProgress.db.collection('laptop_queue').updateOne(
      { userId },
      { $set: { userId, leetCodeSlug, problemTitle: problemTitle || leetCodeSlug, queuedAt: new Date() } },
      { upsert: true }
    );
    return res.status(201).json({ ok: true });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/open-on-laptop/:userId', async (req, res) => {
  try {
    const doc = await UserProgress.db
      .collection('laptop_queue')
      .findOneAndDelete({ userId: req.params.userId });
    return res.json(doc || null);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/open-on-laptop/:userId/status', async (req, res) => {
  try {
    const docs = await UserProgress.db
      .collection('laptop_queue')
      .find({ userId: req.params.userId })
      .project({ leetCodeSlug: 1 })
      .toArray();
    return res.json({ queuedSlugs: docs.map((d) => d.leetCodeSlug) });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/friends/lookup', async (req, res) => {
  try {
    const phones = Array.isArray(req.body?.phones) ? req.body.phones : [];
    if (phones.length === 0) return res.json([]);
    const users = await UserProgress.find({ phone: { $in: phones } })
      .select('userId displayName phone xp streak')
      .lean();
    return res.json(users);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/friends/request', async (req, res) => {
  try {
    const { fromUserId, toUserId } = req.body || {};
    if (!fromUserId || !toUserId || fromUserId === toUserId) {
      return res.status(400).json({ error: 'Invalid fromUserId or toUserId' });
    }
    await UserProgress.updateOne(
      { userId: toUserId, friends: { $ne: fromUserId } },
      { $addToSet: { friendRequests: fromUserId } }
    );
    return res.json({ ok: true });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.get('/friends/requests/:userId', async (req, res) => {
  try {
    const me = await UserProgress.findOne({ userId: req.params.userId })
      .select('friendRequests')
      .lean();
    const requesterIds = me?.friendRequests || [];
    if (requesterIds.length === 0) return res.json([]);
    const requesters = await UserProgress.find({ userId: { $in: requesterIds } })
      .select('userId displayName phone xp streak')
      .lean();
    return res.json(requesters);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/friends/respond', async (req, res) => {
  try {
    const { userId, fromUserId, action } = req.body || {};
    if (!userId || !fromUserId || !['accept', 'decline'].includes(action)) {
      return res.status(400).json({ error: 'Invalid request' });
    }
    await UserProgress.updateOne(
      { userId },
      { $pull: { friendRequests: fromUserId } }
    );
    if (action === 'accept') {
      await Promise.all([
        UserProgress.updateOne({ userId }, { $addToSet: { friends: fromUserId } }),
        UserProgress.updateOne({ userId: fromUserId }, { $addToSet: { friends: userId } }),
      ]);
    }
    return res.json({ ok: true, action });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.delete('/user/:userId', async (req, res) => {
  try {
    const userId = req.params.userId;
    await Promise.all([
      UserProgress.deleteOne({ userId }),
      Submission.deleteMany({ userId }),
      UserProgress.db.collection('bails').deleteMany({ userId }),
    ]);
    return res.json({ ok: true, deleted: userId });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

export default router;
