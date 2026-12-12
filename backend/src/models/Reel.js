import mongoose from 'mongoose';

const reelSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true },
    title: { type: String, required: true },
    category: { type: String, default: 'algorithmic' },
    difficulty: { type: String, default: 'Medium' },
    topic: { type: String, default: 'Algorithms' },
    statement: { type: String, required: true },
    inputSample: { type: String, default: '' },
    outputSample: { type: String, default: '' },
    patternTag: { type: String, default: '' },
    options: { type: Array, default: [] },
    pseudoKeywords: { type: [String], default: [] },
    pseudoHint: { type: String, default: '' },
    pythonSolution: { type: String, default: '' },
    leetCodeSlug: { type: String, required: true, unique: true, index: true },
    problemVisual: { type: mongoose.Schema.Types.Mixed, default: null },
    solutionVisual: { type: mongoose.Schema.Types.Mixed, default: null },
  },
  { timestamps: true }
);

export const Reel = mongoose.model('Reel', reelSchema);
