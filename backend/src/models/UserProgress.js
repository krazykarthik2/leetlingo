import mongoose from 'mongoose';

const userProgressSchema = new mongoose.Schema(
  {
    userId: { type: String, required: true, unique: true, index: true },
    phone: { type: String, unique: true, sparse: true, index: true },
    displayName: { type: String, default: 'LeetLingo User' },
    xp: { type: Number, default: 0 },
    streak: { type: Number, default: 0 },
    hearts: { type: Number, default: 5 },
    completedProblems: { type: [String], default: [] },
    friends: { type: [String], default: [] },
    friendRequests: { type: [String], default: [] },
  },
  { timestamps: true }
);

export const UserProgress = mongoose.model('UserProgress', userProgressSchema);
