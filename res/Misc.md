# Miscellaneous Information

## Design Changes

### 1. GUI Implementation
- **Added `guibased` package** under `calendar.view` with 6 new classes:
  - `CalendarSwingViewImpl`: Main GUI view implementing Swing-based calendar interface
  - `MonthPanel`: Custom panel for rendering month view with clickable day cells
  - `EventDialog`: Dialog for creating/editing events with full form validation
  - `CreateCalendarDialog`: Dialog for creating new calendars
  - `EditCalendarDialog`: Dialog for editing calendar properties
  - `SwingView`: Interface defining GUI view operations
- **Justification**: Provides intuitive visual interface following MVC principles with clear separation between view and controller

### 2. Controller Architecture
- **Added `UiCalController`**: New controller handling GUI interactions via callback pattern
- **Added `UiFeatures` interface**: Defines contract between GUI view and controller, enabling loose coupling
- **Retained `CalController`**: Existing text-based controller unchanged for backward compatibility
- **Justification**: Separate controllers for GUI and CLI preserve single responsibility while sharing the same service layer

### 3. Entry Point Enhancement  
- **Modified `CalendarRunner.main()`**: Now supports three modes:
  - No arguments → launches GUI (default)
  - `--mode interactive` → text-based interactive mode
  - `--mode headless <file>` → batch script execution
- **Justification**: Flexible entry points accommodate different user preferences and automation needs

### 4. View Layer Organization
- **Reorganized structure**: 
  - `textbased/` package: `CalView`, `CalendarView`
  - `guibased/` package: All new Swing components
  - `EventViewData`: Shared DTO used by both view types
- **Justification**: Clear package separation allows independent evolution of GUI and CLI views

## Feature Status
- **Create Calendar**: Working.
- **Select Calendar**: Working.
- **View Month**: Working.
- **Create Event**: Working.
- **Edit Event**: Working.
- **Navigation**: Working.