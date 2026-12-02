import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
export const REELS_PATH = path.resolve(
  __dirname,
  '../../app/src/main/assets/content/reels/reels.json'
);

export function loadExistingReels() {
  if (!fs.existsSync(REELS_PATH)) return [];
  return JSON.parse(fs.readFileSync(REELS_PATH, 'utf8'));
}

export function getNextReelId(reels) {
  let maxNum = 0;
  for (const r of reels) {
    const match = String(r.id || '').match(/reel_(\d+)/);
    if (match) maxNum = Math.max(maxNum, Number(match[1]));
  }
  return `reel_${String(maxNum + 1).padStart(3, '0')}`;
}

function stripHtml(html) {
  return html
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/g, ' ')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&amp;/g, '&')
    .replace(/&quot;/g, '"')
    .replace(/\s+/g, ' ')
    .trim();
}

export async function scrapeRandomUnseenProblem() {
  const existing = loadExistingReels();
  const doneSlugs = new Set(existing.map((r) => r.leetCodeSlug).filter(Boolean));

  const listRes = await fetch('https://leetcode.com/graphql', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'User-Agent':
        'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
      Referer: 'https://leetcode.com/problemset/',
    },
    body: JSON.stringify({
      query: `
        query problemsetQuestionList($categorySlug: String, $limit: Int, $skip: Int) {
          problemsetQuestionList: questionList(
            categorySlug: $categorySlug
            limit: $limit
            skip: $skip
            filters: {}
          ) {
            questions: data {
              paidOnly: isPaidOnly
              titleSlug
            }
          }
        }
      `,
      variables: { categorySlug: '', limit: 200, skip: Math.floor(Math.random() * 1000) },
    }),
  });
  if (!listRes.ok) {
    throw new Error(`Failed to fetch LeetCode problem list: HTTP ${listRes.status}`);
  }
  const listData = await listRes.json();

  const candidates = (listData?.data?.problemsetQuestionList?.questions || []).filter(
    (p) => !p.paidOnly && p.titleSlug && !doneSlugs.has(p.titleSlug)
  );

  if (candidates.length === 0) {
    throw new Error('No unseen free LeetCode problems remaining.');
  }

  const picked = candidates[Math.floor(Math.random() * candidates.length)];
  const slug = picked.titleSlug;

  const gqlRes = await fetch('https://leetcode.com/graphql', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'User-Agent': 'LeetLingo-AIContentMachine/1.0',
    },
    body: JSON.stringify({
      query: `
        query questionData($titleSlug: String!) {
          question(titleSlug: $titleSlug) {
            questionId
            questionFrontendId
            title
            titleSlug
            difficulty
            content
            exampleTestcases
            topicTags { name }
          }
        }
      `,
      variables: { titleSlug: slug },
    }),
  });

  if (!gqlRes.ok) {
    throw new Error(`Failed to fetch GraphQL details for ${slug}: HTTP ${gqlRes.status}`);
  }

  const gqlJson = await gqlRes.json();
  const q = gqlJson?.data?.question;
  if (!q) {
    throw new Error(`LeetCode GraphQL returned no data for ${slug}`);
  }

  return {
    questionId: q.questionFrontendId || q.questionId,
    title: q.title,
    leetCodeSlug: q.titleSlug,
    difficulty: q.difficulty,
    topics: (q.topicTags || []).map((t) => t.name),
    statement: stripHtml(q.content || '').slice(0, 1200),
    exampleTestcases: q.exampleTestcases || '',
    nextReelId: getNextReelId(existing),
  };
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  scrapeRandomUnseenProblem()
    .then((problem) => console.log(JSON.stringify(problem, null, 2)))
    .catch((err) => {
      console.error(err.message);
      process.exit(1);
    });
}
