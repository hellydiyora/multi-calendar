# Changes

## Design Changes
1.  **GUI Implementation**: Added a Swing-based GUI to the application.
    -   **View**: Created `CalendarSwingView`, `MonthPanel`, and `EventDialog` to handle the visual representation and user interaction.
    -   **Controller**: Created `UICalController` to bridge the View and the Model (`CalendarService`). It implements the `Features` interface to handle callbacks from the View.
    -   **Interfaces**: Updated `Features` and `SwingIView` to define the contract for the GUI interactions.

2.  **MVC Pattern**: Adhered to the Model-View-Controller pattern.
    -   The View (`CalendarSwingView`) only handles display and user input forwarding.
    -   The Controller (`UICalController`) handles business logic and model updates.
    -   The Model (`CalendarService`) remains the source of truth.

3.  **Command Callbacks**: Used the `Features` interface to implement the command callback design pattern, allowing the View to trigger actions in the Controller without knowing the implementation details.

## Justification
-   **Swing**: Used Java Swing as required by the assignment.
-   **Separation of Concerns**: Kept the UI logic separate from the business logic to ensure maintainability and testability.
-   **Reusability**: The `CalendarService` was reused without modification, demonstrating the strength of the existing design.

## Features
-   **Create Calendar**: Users can create new calendars with a specified timezone.
-   **Select Calendar**: Users can switch between available calendars.
-   **Month View**: Displays events for the selected month.
-   **Create Event**: Users can create events by clicking on a day or the "Create Event" button.
-   **Edit Event**: Users can edit existing events by clicking on them.
-   **Navigation**: Users can navigate between months.

## UI Refinements (Assignment Extension)
-   **Split Layout**: Implemented a 70/30 split view with the calendar on the left and an event list on the right.
-   **Event List**: Clicking on a day in the calendar updates the event list on the right side.
-   **Default Calendar**: The application now automatically creates a "Default" calendar on startup if none exists.
-   **Improved Creation Dialog**: The "New Calendar" dialog now uses a dropdown for timezones and validates input.
-   **Inline Error Handling**: Event creation errors are now shown directly in the dialog, which remains open for correction.
-   **Month Label**: The month label now correctly updates when navigating between months.
-   **MVC & Command Callbacks**: Refactored `CalendarSwingView` to register listeners in `addFeatures`, adhering to the Command Callbacks pattern.
-   **Error Propagation**: `UICalController` now propagates errors as `RuntimeException` to allow the View to handle them appropriately (e.g., keeping dialogs open).
-   **Date Highlighting**: The selected date in the calendar grid is now visually highlighted.
-   **Custom Repetition**: The "Create Event" dialog now allows selecting specific days of the week for repetition instead of generic dropdown options.
-   **Edit Buttons**: Added "Edit" buttons next to each event in the list for easier access.
-   **Edit Calendar**: Added an "Edit Calendar" button to rename the calendar or change its timezone.
-   **Event Editing Fixes**: Fixed issues where editing an event created a duplicate and prevented time updates. Also ensured correct timezone display.
-   **Duplicate Event Bug Fix**: Modified `EventService` to avoid in-place modification of events during updates, ensuring the repository correctly identifies and removes the old event before adding the new one.
-   **Calendar Selection Fix**: Fixed an issue where editing a calendar would reset the selection to the first calendar. Now it correctly re-selects the edited calendar.
-   **Atomic Event Time Update**: Implemented `updateEventTime` to handle start and end time updates atomically, improving reliability and fixing issues with series updates.
-   **Timezone Display Fix**: Fixed an issue where events were displayed on incorrect days (or duplicated) when the calendar timezone differed from the system timezone. The view now correctly groups events using the calendar's timezone.
-   **Event List UI Improvement**: Updated the event list to show full details (Subject, Start/End Time, Location, Description, Private status) using rich text formatting.
-   **Create Event Dialog UI Improvement**: Adjusted the layout of the "Repeats On" checkboxes to ensure weekday labels are clearly visible.
-   **Event List Spacing Fix**: Adjusted the event list layout to reduce excessive vertical spacing between events.
-   **Event Edit Bug Fix**: Fixed an "Unknown property: isPrivate" error when editing an event's privacy status.
-   **Timezone Label**: Added the current calendar's timezone ID to the main calendar label for better visibility.
