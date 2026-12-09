# Course-Scheduler
A desktop course scheduling application written in Kotlin with Compose for Desktop (Material 3),
backed by an Apache Derby (Java DB) database.

## Requirements
- JDK 21
- A Derby network server on `localhost:1527` with the `CourseSchedulerDB` database
  (`app.semester`, `app.course`, `app.student`, `app.schedule` tables)

## Build and run
```sh
./gradlew run        # start the app
./gradlew build      # compile and run tests
./gradlew packageDistributionForCurrentOS   # native installer (.deb / .dmg / .msi)
```

Database settings can be overridden with `COURSE_SCHEDULER_DB_URL`, `COURSE_SCHEDULER_DB_USER`
and `COURSE_SCHEDULER_DB_PASSWORD` (environment variables or `-D` system properties).
