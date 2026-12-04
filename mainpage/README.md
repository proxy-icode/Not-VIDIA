# Student Hub MVP homepage

This Ktor homepage is an independent student project concept. It uses a compact black and Leeds-green palette and groups the app's current features with links to external university services.

From the repository root, start the web app with `gradlew.bat run` on Windows or `./gradlew run` on macOS/Linux. It listens on port 8080 by default.

## Homepage features

- `mainpage/main/resources/static/index.html` contains the homepage and navigation.
- `mainpage/main/resources/static/styles.css` contains the responsive visual system.
- `mainpage/main/resources/static/app.js` loads timetable and notification data, supports day/week/month views, date navigation, session filtering, manual refresh, and the notification drawer.
- The timetable card displays session title, module, lecturer, time, room, map link, and access notes when those values exist in the timetable record.
- The next eligible in-person session links to `/check-in`. The QR scanner currently receives a room code but does not validate or save attendance.
- Email, Minerva, library, campus map, sport and events are external links because those services do not have app modules here yet.

## Ktor integration

- `GET /api/dashboard?date=YYYY-MM-DD&view=day|week|month` reads the timetable repository and notifications. Empty timetables return labelled example data.
- `POST /api/notifications/{id}/read` marks a notification as read for the current server process.
- The timetable adapter uses `Lesson`, `Module`, and `tt_db`. The database path defaults to `timetable.db` in the app's working directory.
- The timetable branch's `TTUI` is a Swing desktop view. The web page shares its data model and SQLite repository; the Ktor app does not start the Swing UI.
- Notifications are currently held in memory. Durable attendance and notification records, login, and email integration remain backend work.

## Running locally

The project targets JVM 17. Make sure `JAVA_HOME` points to an installed JDK (the Gradle wrapper cannot use a JDK installer executable or archive as `JAVA_HOME`). If Gradle's user cache is unavailable, set `GRADLE_USER_HOME` to a writable directory before running `gradlew.bat run`.
