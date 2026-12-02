import { Router } from 'express';
import { UserProgress } from '../models/UserProgress.js';
import { Submission } from '../models/Submission.js';
import { Reel } from '../models/Reel.js';

const router = Router();

router.get('/health', (_req, res) => {
  res.json({ ok: true, service: 'leetlingo-backend', timestamp: new Date().toISOString() });
});

router.get('/progress/:userId', async (req, res) => {
  try {
    const progress = await UserProgress.findOne({ userId: req.params.userId });
    if (!progress) {
      return res.json({
        userId: req.params.userId,
        displayName: req.params.userId,
        xp: 0,
        streak: 0,
        hearts: 5,
        completedProblems: [],
      });
    }
    return res.json(progress);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

router.post('/progress/:userId/sync', async (req, res) => {
  try {
    const { displayName, xp, streak, hearts, completedProblems } = req.body;
    const update = {};
    if (displayName !== undefined) update.displayName = displayName;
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
    const reel = req.body;
    if (!reel?.id || !reel?.title || !reel?.leetCodeSlug) {
      return res.status(400).json({ error: 'id, title, and leetCodeSlug are required' });
    }
    const saved = await Reel.findOneAndUpdate(
      { leetCodeSlug: reel.leetCodeSlug },
      reel,
      { new: true, upsert: true }
    );
    return res.status(201).json(saved);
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

export default router;
