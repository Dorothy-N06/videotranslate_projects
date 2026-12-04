# Video Player Package Refactor Implementation Plan

**Goal:** Group the video-player source files by responsibility without changing runtime behaviour.

**Architecture:** Keep `comp3011` as the base package and move classes into `app`, `audio`, `controller`, `effect`, `model`, and `ui` subpackages. Update package declarations, imports, JavaDoc links, and Maven launch class names to preserve the existing JavaFX entry point.

**Tech Stack:** Java 25, JavaFX, JavaCV, Maven.

## Global Constraints

- Preserve every class name and existing public API.
- Do not modify playback/effect behaviour.
- Keep the Maven JavaFX launch and shaded-JAR entry points working.
- Do not touch sibling assignments.

## Task 1: Establish a build baseline

- [ ] Run `mvn test` before the refactor.
- [ ] Record existing compilation/test results.

## Task 2: Move production packages

- [ ] Move application launch classes to `comp3011.app`.
- [ ] Move `AudioPlayer` to `comp3011.audio`.
- [ ] Move frame processing classes to `comp3011.effect`.
- [ ] Move MVC classes and metadata records to `comp3011.controller`, `comp3011.model`, and `comp3011.ui`.
- [ ] Update all imports, JavaDoc links, and Maven main-class references.

## Task 3: Verify the refactor

- [ ] Run `mvn test` after the refactor.
- [ ] Confirm the Maven JavaFX entry point refers to `comp3011.app.VideoPlayerApp`.
