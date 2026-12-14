# Skill GAP — Student Skill Analysis & Learning Roadmap

Analyze student skill gaps against target tech roles, visualize readiness scores with an interactive SVG competency radar, and follow a personalized learning roadmap backed by InsForge.

## Live Links

- **Vercel Production**: https://skill-gap-insforge.vercel.app
- **Vercel `/skill-gap` Route**: https://skill-gap-insforge.vercel.app/skill-gap
- **InsForge Function Source**: https://sz2ur75g.function2.insforge.app/skill-gap

## Features

- **Target Role Benchmarks**: Filter roles by category, inspect salary ranges and skill requirements, or create custom target roles when signed in.
- **Skill Proficiency Matrix**: Rate current proficiency from `0` (None) to `5` (Expert) with weighted readiness scoring (`critical`, `high`, `medium` priorities).
- **Competency Radar & Category Mastery**: Live SVG radar chart comparing your skill footprint against the role target, plus per-category mastery progress bars.
- **Personalized Learning Roadmap**: Auto-generated prioritized study tasks with status filtering (`All`, `To Do`, `In Progress`, `Completed`), custom task creation, and study notes.
- **InsForge Cloud Sync & Guest Mode**: Works offline/unauthenticated via `localStorage` drafts, or sign in via InsForge Auth (Email/Password, OTP verification, Google/GitHub OAuth) to persist assessments in InsForge Database.

## Project Files

- `index.html` — Self-contained Vanilla JS + CSS web app using `@insforge/sdk`.
- `vercel.json` — Rewrites `/skill-gap` and `/skill-gap/*` to `/index.html` for Vercel static hosting.

## Deploy on Vercel

```bash
vercel --prod
```
