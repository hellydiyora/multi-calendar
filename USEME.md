# Calendar Application - User Manual

This application allows you to create and manage events across multiple calendars, each with its own timezone. It supports creating single and recurring events, editing, and copying events between calendars with full timezone conversion.

## System Requirements

- Java JDK 11 or newer
- Gradle (included via wrapper)

---

## Building the Application

From the project root directory:

```bash
./gradlew jar
```

This creates the executable JAR in `build/libs/calendar-1.0.jar`

---

## Running the Application

The calendar application supports three modes:

### 1. GUI Mode (Default)

Launch the graphical user interface by running the JAR without arguments:

```bash
java -jar build/libs/calendar-1.0.jar
```

Or simply **double-click** the JAR file.

### 2. Interactive Mode

Run commands interactively in the terminal:

```bash
java -jar build/libs/calendar-1.0.jar --mode interactive
```

Type commands one at a time, press Enter to execute. Type `exit` to quit.

### 3. Headless Mode

Execute a script file containing commands:

```bash
java -jar build/libs/calendar-1.0.jar --mode headless res/commands.txt
```

Replace `res/commands.txt` with the path to your command file.

---

## Using the GUI

### Creating a Calendar

1. Click the **"New Calendar"** button
2. Enter a calendar name (e.g., "Work", "Personal")
3. Enter a timezone (e.g., `America/New_York`, `Europe/London`, `Asia/Tokyo`)
4. Click **Create**

### Selecting a Calendar

Use the **dropdown menu** at the top of the window to switch between calendars. The selected calendar's events will be displayed in the month view.

### Navigating the Calendar

- Click **"< Prev Month"** to view the previous month
- Click **"Next Month >"** to view the next month
- The current month and year are displayed in the center

### Viewing Events

- Click on any **day in the month view** to see events scheduled for that day
- Events are displayed in the **right panel** with their details (time, description, location, etc.)
- **Private events** are marked accordingly

### Creating an Event

1. Click the **"Create Event"** button at the bottom
2. Fill in the event details:
   - **Subject**: Event name (required)
   - **Start Date & Time**: When the event begins
   - **End Date & Time**: When the event ends
   - **Description**: Additional details (optional)
   - **Location**: Where the event takes place (optional)
   - **Private**: Check to mark as private
3. For **recurring events**:
   - **Repeats**: Select days (Sun/Mon/Tue/Wed/Thu/Fri/Sat)
   - **Occurrences**: Number of times to repeat, OR
   - **Until**: End date for recurrence
4. Click **Save**

### Editing an Event

1. Select the day containing the event
2. Click the **"Edit Event"** button next to the event in the list
3. Modify the desired fields in the dialog
4. For **series events**, choose:
   - **Update this event only**: Modify single occurrence
   - **Update all events**: Modify entire series
   - **Update from this point forward**: Split series and update future events
5. Click **Save**

### Editing a Calendar

1. Select the calendar from the dropdown
2. Click the **"Edit Calendar"** button
3. Modify the calendar name or timezone
4. Click **Save**

---

## Command Reference (Interactive/Headless Mode)

### Managing Calendars

**Create a calendar:**
```
create calendar --name "Work" --timezone "America/New_York"
```

**List all calendars:**
```
list calendars
```

**Switch to a calendar:**
```
use calendar --name "Work"
```

**Edit calendar name:**
```
edit calendar --name "Work" --property name "Work Calendar"
```

**Edit calendar timezone:**
```
edit calendar --name "Work Calendar" --property timezone "America/Los_Angeles"
```

### Creating Events

**Timed event:**
```
create event "Team Meeting" from 2025-11-20T10:00 to 2025-11-20T11:00
```

**All-day event:**
```
create event "Holiday Party" on 2025-12-15
```

**Event with details:**
```
create event "Conference" from 2025-11-25T09:00 to 2025-11-25T17:00 --description "Annual tech conference" --location "Convention Center" --private
```

**Repeating event (specific days):**
```
create event "Standup" from 2025-11-20T09:00 to 2025-11-20T09:15 repeats MTWRF for 5 times
```

**Repeating event (until date):**
```
create event "Weekly Review" from 2025-11-20T15:00 to 2025-11-20T16:00 repeats F until 2025-12-31
```

**Monthly recurring event:**
```
create event "Monthly Report" from 2025-11-01T10:00 to 2025-11-01T11:00 repeats monthly for 12 times
```

### Querying Events

**Events on a specific date:**
```
print events on 2025-11-20
```

**Events in a date range:**
```
print events from 2025-11-20T08:00 to 2025-11-20T18:00
```

**Check if busy:**
```
show status on 2025-11-20T10:30
```

### Editing Events

**Edit event subject:**
```
edit event subject "Team Meeting" from 2025-11-20T10:00 to 2025-11-20T11:00 with "1-on-1"
```

**Edit event time:**
```
edit event end "Standup" from 2025-11-20T09:00 to 2025-11-20T09:15 with 2025-11-20T09:30
```

### Copying Events Between Calendars

**Copy a single event:**
```
copy event "Daily Sync" on 2025-11-20T09:00 --target "Home" to 2025-12-01T14:00
```

**Copy all events on a date (with timezone conversion):**
```
copy events on 2025-11-20 --target "Home" to 2025-12-01
```

**Copy events in a date range (with timezone conversion):**
```
copy events between 2025-11-20 and 2025-11-30 --target "Home" to 2025-12-01
```

### Exporting

**Export calendar to CSV:**
```
export cal /path/to/output.csv
export cal /path/to/output.ical
```

### Other Commands

**Show help:**
```
help
```

**Exit (interactive mode only):**
```
exit
```