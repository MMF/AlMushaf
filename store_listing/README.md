# Store listing

Files for the app's store page.

- `privacy-policy.html` (English) and `privacy-policy-ar.html` (Arabic): the privacy policy,
  generated from the same text the app shows under Settings → Privacy policy. Regenerate them
  when that text changes; do not edit them by hand.

A store needs the policy at a public web address. With this repository public, GitHub Pages can
serve these files: repository Settings → Pages → "Deploy from a branch" → `main`, folder `/`.
The address is then `https://<user>.github.io/AlMushaf/store_listing/privacy-policy.html`.
