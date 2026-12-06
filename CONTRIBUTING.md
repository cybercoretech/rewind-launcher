# 🛠️ Contributing to Rewind Launcher

Thanks for helping shape a home screen with personality. Keep changes focused,
testable, and consistent with Rewind's local-first privacy model.

## 🧭 Before opening an issue

- Use the **🐛 Bug report** form for reproducible problems.
- Use **✨ Feature request** for a user need and proposed direction.
- Use **🎨 Visual or UX feedback** for layout, interaction, accessibility, or
  design polish.
- Do not publish security vulnerabilities in a public issue. Follow
  [SECURITY.md](SECURITY.md).

## ✅ Local checks

For website or asset changes:

```sh
cd website
npm ci
npm run check
npm run build
npm audit --audit-level=high
```

For Android changes, run the relevant Gradle tests, lint, build, and privacy
checks described in [`.github/workflows/android.yml`](.github/workflows/android.yml).

## 📼 Pull requests

Keep pull requests small enough to review, describe the user-facing result,
include before/after screenshots for visual changes, and use the pull request
template as a checklist. Mention follow-up work instead of hiding it in the
diff.

Do not include credentials, tokens, private keys, or personal device data.
