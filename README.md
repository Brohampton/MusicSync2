# Drive Music Sync

This Android app copies songs from a Google Drive folder into your phone's **Music/DriveSync** folder.
Offline Music Player (or any other music player) then plays them like any other song on your phone.

- Put songs in the Drive folder on your Windows PC, and they show up on your phone on their own (Wi-Fi only, every few hours).
- Subfolders on Drive are recreated on the phone.
- Changed and renamed files are updated.
- If you remove a song from Drive, the phone **asks you** before deleting it.
- If you delete a song on the phone, it isn't downloaded again unless you choose "Re-download".

You only do this setup once. It takes about 20 minutes.

---

## 1. Windows PC: make the music folder

1. Install **Google Drive for desktop** (google.com/drive/download) and sign in.
2. Open the Google Drive drive (usually `G:`) → **My Drive**, and make a folder named something like **Music Sync**.
3. Copy your songs into it. You can use subfolders, for example by artist or album.

(You can also just upload the songs at drive.google.com.)

## 2. Google Cloud: let the app read your Drive (one time)

Go to **console.cloud.google.com** and sign in with the **same Google account** you use for Drive.

1. **Create a project.** Use the project picker at the top → *New project* → name it `Drive Music Sync` → *Create* → select it.
2. **Turn on the Drive API.** Search for "Google Drive API" → *Enable*.
3. **Set up the sign-in screen.** Search for "Google Auth Platform" (or *APIs & Services → OAuth consent screen*) → *Get started*:
   - App name: `Drive Music Sync`. Support email: your email.
   - Audience: **External**. Contact email: your email. Agree, then *Create*.
4. **Add the Drive permission.** *Data Access* → *Add or remove scopes* → find
   `.../auth/drive.readonly` (search "drive.readonly") → tick it → *Update* → *Save*.
5. **Add yourself as a tester.** *Audience* → *Test users* → *Add users* → enter your Gmail → *Save*.
6. **Register the app.** *Clients* → *Create client* → Application type **Android**:
   - Package name: `com.billy.drivesync`
   - SHA-1 certificate fingerprint: the SHA-1 line from **Signing key - keep private.txt**
   - *Create*.
7. **Stop the weekly sign-in.** *Audience* → **Publish app** → *Confirm*.
   While an app is in "Testing", Google signs you out every 7 days. Publishing stops that.
   When you sign in, Google will say *"Google hasn't verified this app"*. That's expected, because it's your own app.
   Tap **Advanced → Go to Drive Music Sync**.

## 3. GitHub: build the app

1. Create a new repository (private is fine), for example `drive-music-sync`.
2. Upload **everything in this folder**, including the hidden `.github` folder, keeping the folder structure.
   - If the `.github` folder doesn't come along with your upload: *Add file → Create new file*, type the name
     `.github/workflows/build.yml`, paste in the contents of that file, and commit.
3. Add two secrets: **Settings → Secrets and variables → Actions → New repository secret**.
   - `KEYSTORE_PASSWORD`: the password from the text file
   - `KEYSTORE_BASE64`: the long line from the text file
4. Open the **Actions** tab. If a build failed earlier because the secrets weren't there yet, tap it → **Re-run jobs**.
   Otherwise, open the "Build app" workflow → **Run workflow**. A build takes about 3–5 minutes.
5. When it finishes with a green check, the APK appears under **Releases** on the repo's main page.

## 4. Phone: install and connect

1. Sign in to github.com on your phone, open the repo → **Releases** → tap `DriveMusicSync-N.apk`.
2. Android will ask to allow installs from your browser. Allow it → **Install**.
   (If Play Protect warns you, choose *Install anyway*. It just doesn't recognize apps you built yourself.)
3. Open **Drive Music Sync** → allow notifications and music access.
4. Tap **Connect Google Drive** → pick your account → allow.
5. Pick your **Music Sync** folder → **Sync this folder**. The first sync starts right away.
6. Tap **Let it sync in the background** → *Allow*. On Samsung, also go to
   *Settings → Battery → Background usage limits → Never sleeping apps → add Drive Music Sync*.
   Otherwise Samsung may stop background syncs.
7. Open Offline Music Player. The songs should be there. If they aren't, use its "Scan music" or refresh option,
   and make sure the `Music/DriveSync` folder isn't hidden or filtered out in its settings.

## Updating the app later

Change the code, upload it to GitHub, and a new release builds automatically. Install it the same way. It updates
over the old app and keeps your settings, as long as the signing key stays the same.

## Troubleshooting

| What you see | Fix |
|---|---|
| "Couldn't connect… 10:" | The package name or SHA-1 in the Google Cloud Android client doesn't match. Check them against the text file. |
| "Google Drive error 403 … accessNotConfigured" | The Google Drive API isn't turned on in your Cloud project (step 2.2). |
| "access_denied" / "app is blocked" | Add yourself as a test user (2.5), or publish the app (2.7). |
| Asked to sign in again every week | Publish the app (step 2.7). |
| Background syncs don't happen | Do step 4.6 (battery settings). "Sync now" always works. |
| Build fails on GitHub | Open the failed run, copy the red error lines, and send them to Claude. |
