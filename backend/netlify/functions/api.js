import 'dotenv/config';
import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import mongoose from 'mongoose';
import serverless from 'serverless-http';
import apiRouter from '../../src/routes/api.js';

const app = express();
app.use(helmet());
app.use(cors({ origin: process.env.CORS_ORIGIN || '*' }));
app.use(express.json());
app.use('/api', apiRouter);
app.use('/.netlify/functions/api', apiRouter);

let isConnected = false;

async function ensureDb() {
  if (isConnected || mongoose.connection.readyState === 1) return;
  if (!process.env.MONGODB_URI) {
    throw new Error('MONGODB_URI is not set');
  }
  await mongoose.connect(process.env.MONGODB_URI);
  isConnected = true;
}

const serverlessHandler = serverless(app);

export const handler = async (event, context) => {
  context.callbackWaitsForEmptyEventLoop = false;
  await ensureDb();
  return serverlessHandler(event, context);
};
