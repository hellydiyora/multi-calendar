import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.Event;
import calendar.service.EventSeriesBuilder;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for EventSeriesBuilder.
 * This class tests the builder in isolation, which allows us to
 * test the internal validation logic (the "dead code" that
 * EventLogicService prevents) for full coverage.
 */
public class EventSeriesBuilderTest {

  private EventSeriesBuilder builder;
  private final ZoneId testZone = ZoneId.of("America/New_York");
  private final LocalDate testDate = LocalDate.parse("2025-01-01");
  private final LocalTime testTime = LocalTime.parse("10:00");

  /**
   * Set up to run before each test case.
   */
  @Before
  public void setUp() {
    builder = new EventSeriesBuilder();
  }

  @Test
  public void testBuilderFailsWithNullSubject() {
    builder.zone(testZone);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      builder.build();
    });
    assertEquals("Subject is required.", ex.getMessage());
  }

  @Test
  public void testBuilderFailsWithNullStartDate() {
    builder.zone(testZone).subject("Test");
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      builder.build();
    });
    assertEquals("Start date is required.", ex.getMessage());
  }

  @Test
  public void testBuilderFailsWithEndTimeButNoStartTime() {
    builder.zone(testZone).subject("Test").startDate(testDate).endTime(testTime);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      builder.build();
    });
    assertEquals("Cannot specify end time without start time.", ex.getMessage());
  }

  @Test
  public void testBuilderFailsWithNullZone() {
    builder.subject("Test").startDate(testDate);
    IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
      builder.build();
    });
    assertEquals("ZoneId is required for event creation.", ex.getMessage());
  }

  @Test
  public void testBuilderDefaultsEndTimeWhenOnlyStartTimeIsSet() {
    builder.zone(testZone)
        .subject("Test")
        .startDate(testDate)
        .startTime(testTime);
    var events = builder.build();
    assertEquals(1, events.size());
    var start = testDate.atTime(testTime).atZone(testZone).toInstant();
    assertEquals(start.plusSeconds(3600), events.get(0).getEnd());
  }

  @Test
  public void testBuilderFailsWithForOnNonRepeatingEvent() {
    builder.zone(testZone)
        .subject("Test")
        .startDate(testDate)
        .forTimes(5);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      builder.build();
    });
    assertTrue(ex.getMessage().contains("Cannot specify 'forTimes' or 'until'"));
  }

  @Test
  public void testRepeatsInvalid() {
    assertThrows(IllegalArgumentException.class, () -> {
      builder.repeats("invalid");
    });
  }

  @Test
  public void testRepeatsNull() {
    builder.repeats(null);
  }

  @Test
  public void testBuildSeriesWithUntil() {
    builder.zone(testZone)
        .subject("Series")
        .startDate(testDate)
        .repeats("M")
        .until(testDate.plusDays(2));

    var events = builder.build();

    builder.repeats("W");

    builder.repeats("MTWRFSU");

    events = builder.build();
    assertEquals(3, events.size());
  }

  @Test(expected = IllegalArgumentException.class)
  public void testOccurrencesZero() {
    builder.zone(testZone)
        .subject("Series")
        .startDate(testDate)
        .repeats("daily")
        .forTimes(0)
        .build();
  }

  @Test(expected = IllegalArgumentException.class)
  public void testUntilBeforeStart() {
    builder.zone(testZone)
        .subject("Series")
        .startDate(testDate)
        .repeats("daily")
        .until(testDate.minusDays(1))
        .build();
  }

  @Test(expected = IllegalArgumentException.class)
  public void testStartEndDifferentDays() {
    builder.zone(testZone)
        .subject("Series")
        .startDate(testDate)
        .endDate(testDate.plusDays(1))
        .repeats("daily")
        .forTimes(3)
        .build();
  }

  @Test
  public void testMonthlySeries() {
    builder.zone(testZone)
        .subject("Monthly Series")
        .startDate(testDate)
        .repeats("monthly")
        .forTimes(3)
        .build();

    List<Event> events = builder.build();
    assertEquals(3, events.size());
    assertEquals(testDate, events.get(0).getStart().atZone(testZone).toLocalDate());
    assertEquals(testDate.plusMonths(1), events.get(1).getStart().atZone(testZone).toLocalDate());
    assertEquals(testDate.plusMonths(2), events.get(2).getStart().atZone(testZone).toLocalDate());
  }

  @Test
  public void testMonthlySeriesWithUntil() {
    builder.zone(testZone)
        .subject("Monthly Series Until")
        .startDate(testDate)
        .repeats("monthly")
        .until(testDate.plusMonths(2).plusDays(1));

    List<Event> events = builder.build();
    assertEquals(3, events.size());
  }

  @Test
  public void testSingleOccurrenceSeries() {
    builder.zone(testZone)
        .subject("Single Occurrence")
        .startDate(testDate)
        .repeats("MTWRFSU")
        .forTimes(1);

    List<Event> events = builder.build();
    assertEquals(1, events.size());
  }

  @Test
  public void testVeryLargeOccurrenceCount() {
    builder.zone(testZone)
        .subject("Large Series")
        .startDate(testDate)
        .repeats("MTWRFSU")
        .forTimes(100);

    List<Event> events = builder.build();
    assertEquals(100, events.size());
  }

  @Test
  public void testUntilDateEqualsStartDate() {
    builder.zone(testZone)
        .subject("Until Equals Start")
        .startDate(testDate)
        .repeats("MTWRFSU")
        .until(testDate);

    List<Event> events = builder.build();
    assertEquals(1, events.size());
  }

  @Test
  public void testMonthlyOn31st() {
    LocalDate jan31 = LocalDate.of(2025, 1, 31);
    builder.zone(testZone)
        .subject("Monthly on 31st")
        .startDate(jan31)
        .repeats("monthly")
        .forTimes(3);

    List<Event> events = builder.build();
    assertEquals(3, events.size());
    assertEquals(jan31, events.get(0).getStart().atZone(testZone).toLocalDate());
  }

  @Test
  public void testWeeklyAllDays() {
    builder.zone(testZone)
        .subject("All Days Weekly")
        .startDate(testDate)
        .repeats("MTWRFSU")
        .forTimes(7);

    List<Event> events = builder.build();
    assertEquals(7, events.size());
  }
}