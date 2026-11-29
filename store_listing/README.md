# Store listing

Files for the app's store page.

- `privacy-policy.html` (English) and `privacy-policy-ar.html` (Arabic): the privacy policy,
  generated from the same text the app shows under Settings → Privacy policy. Regenerate them
  when that text changes; do not edit them by hand.

A store needs the policy at a public web address. The addresses to give the store are the
GitHub Pages ones:

- English: https://mmf.github.io/AlMushaf/store_listing/privacy-policy.html
- Arabic: https://mmf.github.io/AlMushaf/store_listing/privacy-policy-ar.html

They work once Pages is switched on for the repository: Settings → Pages → "Deploy from a
branch" → `main`, folder `/ (root)`. The empty `.nojekyll` file in the repository root tells
Pages to serve the files as they are.
