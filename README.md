# SkillBridge

Flutter web + Firebase (Auth, Firestore, Storage, Hosting, Cloud Functions), Riverpod, GoRouter, FL Chart, PDF export.

## Setup
1. `flutter create . --platforms web` (generates missing platform files; keeps `lib/`), then `flutter pub get`
2. Create a Firebase project; enable Auth (Email/Password), Firestore, Storage; Functions needs the Blaze plan.
3. `dart pub global activate flutterfire_cli && flutterfire configure` then put the generated values into `lib/core/utils/firebase_initializer.dart` (or use `DefaultFirebaseOptions`).
4. `cd functions && npm install && cd ..`
5. `firebase deploy --only firestore:rules,firestore:indexes,storage,functions`
6. Create the first admin (service-account key required, never commit it):
   `GOOGLE_APPLICATION_CREDENTIALS=./serviceAccount.json node scripts/create_first_admin.js admin@college.edu "Admin Name"`
   Further admins/mentors are created by an admin (Mentors page → Add mentor; callable `createAdmin`).
7. `flutter build web && firebase deploy --only hosting`

## Roles & security
- Public registration creates **students only** (enforced in Firestore rules). Mentors/admins are provisioned via Cloud Functions / Admin SDK.
- Router guards + Firestore/Storage rules enforce role access. Students must verify email.
- Mentors can only access students assigned to them (`mentorAssignments/{mentorId}_{studentId}`).

## Scoring (transparent)
Level = weighted average of available sources (self 20%, test 40%, mentor-verified 40%). Gap = required − level. Readiness = Σmin(level, required) ÷ Σrequired. Sources are stored separately in `studentSkills`.

## Known limitations
- Assessment grading runs client-side and `correctIndex` is readable by students; move grading to a Cloud Function before using assessments for high-stakes decisions.
- Test scores are written by the client; the rules limit fields but cannot prove authenticity.
- Career skill requirements are built-in defaults in `shared/models/skill_model.dart` (not yet editable in the admin UI).
- Learning resources are generic suggestions, not curated links.
- Code was written without running `flutter analyze`/build; expect to fix small compile issues on first build.
