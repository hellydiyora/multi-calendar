import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.Calendar;
import calendar.model.CalendarInterface;
import calendar.model.repository.EventRepository;
import java.time.ZoneId;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for the Calendar model class.
 * This test suite covers all validation logic in the constructor and setters,
 * as well as the equals, hashCode, and toString methods.
 */
public class CalendarTest {

  private ZoneId testZone;

  /**
   * Test to run before each test.
   */
  @Before
  public void setUp() {
    testZone = ZoneId.of("UTC");
  }

  @Test
  public void testConstructorHappyPath() {
    CalendarInterface cal = new Calendar("Work", testZone);

    assertEquals("Work", cal.getName());
    assertEquals(testZone, cal.getTimezone());
    assertNotNull(cal.getEventRepository());
  }

  @Test
  public void testConstructorFailsOnNullName() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new Calendar(null, testZone);
    });
    assertEquals("Calendar name cannot be null or empty.", ex.getMessage());
  }

  @Test
  public void testConstructorFailsOnBlankName() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new Calendar("   ", testZone);
    });
    assertEquals("Calendar name cannot be null or empty.", ex.getMessage());
  }

  @Test
  public void testConstructorFailsOnNullTimezone() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new Calendar("Work", null);
    });
    assertEquals("Timezone cannot be null.", ex.getMessage());
  }

  @Test
  public void testSetNameHappyPath() {
    CalendarInterface cal = new Calendar("Work", testZone);
    cal.setName("Home");
    assertEquals("Home", cal.getName());
  }

  @Test
  public void testSetNameFailsOnNull() {
    CalendarInterface cal = new Calendar("Work", testZone);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      cal.setName(null);
    });
    assertEquals("Calendar name cannot be null or empty.", ex.getMessage());
  }

  @Test
  public void testSetNameFailsOnBlank() {
    CalendarInterface cal = new Calendar("Work", testZone);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      cal.setName(" ");
    });
    assertEquals("Calendar name cannot be null or empty.", ex.getMessage());
  }

  @Test
  public void testSetTimezoneHappyPath() {
    CalendarInterface cal = new Calendar("Work", testZone);
    ZoneId newZone = ZoneId.of("America/New_York");
    cal.setTimezone(newZone);
    assertEquals(newZone, cal.getTimezone());
  }

  @Test
  public void testSetTimezoneFailsOnNull() {
    CalendarInterface cal = new Calendar("Work", testZone);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      cal.setTimezone(null);
    });
    assertEquals("Timezone cannot be null.", ex.getMessage());
  }

  @Test
  public void testGetEventRepository() {
    CalendarInterface cal = new Calendar("Work", testZone);
    EventRepository repo = cal.getEventRepository();
    assertNotNull(repo);
  }

  @Test
  public void testEqualsLogic() {
    CalendarInterface cal1 = new Calendar("Work", testZone);
    String notAcalendar = "Work";

    assertEquals(cal1, cal1);
    assertNotEquals(null, cal1);
    assertNotEquals(cal1, notAcalendar);

    CalendarInterface cal2 = new Calendar("Work", testZone);
    assertEquals(cal1, cal2);

    CalendarInterface cal3 = new Calendar("Home", testZone);
    assertNotEquals(cal1, cal3);
  }

  @Test
  public void testHashCode() {
    CalendarInterface cal1 = new Calendar("Work", testZone);
    CalendarInterface cal2 = new Calendar("Work", testZone);
    CalendarInterface cal3 = new Calendar("Home", testZone);

    assertEquals(cal1.hashCode(), cal2.hashCode());
    assertNotEquals(cal1.hashCode(), cal3.hashCode());
  }

  @Test
  public void testToString() {
    CalendarInterface cal = new Calendar("MyCal", testZone);
    String expected = "Calendar{'MyCal', timezone=UTC}";
    assertEquals(expected, cal.toString());
  }
}