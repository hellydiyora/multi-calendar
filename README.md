# Multi-Calendar Application

A Java-based multi-user calendar application designed to handle timezone-aware scheduling, recurring events, and automatic conflict detection through an extensible, object-oriented architecture.

## Overview

Managing schedules across different time zones and handling recurring events introduces challenges in scheduling accuracy, conflict management, and code maintainability.

This application addresses these challenges using SOLID design principles, the MVC architectural pattern, and comprehensive automated testing.

## Key Features

- Multi-calendar and multi-user scheduling
- Timezone-aware event management
- Recurring event scheduling
- Automatic detection of overlapping events
- Command-based event operations
- Extensible and modular architecture
- Comprehensive automated testing

## Architecture & Design

The application follows the Model-View-Controller (MVC) architecture to maintain separation of concerns and improve scalability, maintainability, and testability.

### Design Patterns

- **MVC:** Separates business logic, presentation, and user interactions.
- **Command Pattern:** Encapsulates calendar operations into independent, reusable commands.
- **Decorator Pattern:** Supports extending functionality without modifying existing components.
- **SOLID Principles:** Promotes loosely coupled, maintainable, and extensible code.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Application development |
| MVC | Software architecture |
| SQLite | Data persistence |
| JUnit | Automated testing |
| JaCoCo | Code coverage analysis |
| PIT | Mutation testing |

## Testing & Quality Assurance

| Metric | Result |
|---|---|
| Test Coverage | 95%+ |
| Mutation Score | 88% |

The test suite covers event scheduling, timezone conversions, recurring events, conflict detection, and edge cases.

Mutation testing was used to evaluate the effectiveness of the test suite beyond traditional code coverage measurements.

## Project Goals

- Apply object-oriented design principles to a real-world scheduling problem.
- Develop maintainable and extensible software architecture.
- Handle complex scheduling scenarios reliably.
- Validate application behavior through automated testing.

## Contributors

Originally developed as a collaborative academic project for CS5010 — Programming Design Paradigms at Northeastern University.

- Helly Diyora
- [Team member names]

## Portfolio

[Explore my portfolio](https://helly-diyora.netlify.app/)
