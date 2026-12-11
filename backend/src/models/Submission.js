import mongoose from 'mongoose';

const submissionSchema = new mongoose.Schema(
  {
    userId: { type: String, required: true, index: true },
    problemSlug: { type: String, required: true },
    problemTitle: { type: String, required: true },
    difficulty: {
      type: String,
      enum: ['Easy', 'Medium', 'Hard', 'Unknown'],
      default: 'Unknown',
    },
    pattern: { type: String, default: 'General' },
    status: { type: String, default: 'Accepted' },
    source: {
      type: String,
      enum: ['extension', 'android', 'web'],
      default: 'extension',
    },
    notes: { type: String, default: '' },
  },
  { timestamps: true }
);

export const Submission = mongoose.model('Submission', submissionSchema);
