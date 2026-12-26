import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.CalendarEvent;
import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.model.repository.EventRepository;
import calendar.model.repository.InMemoryEventRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * A class to test {@link InMemoryEventRepository}.
 * This test works with Instants (UTC).
 */
public class InMemoryEventRepositoryTest {

  private EventRepository repository;

  private final Instant start1 = Instant.parse("2024-01-15T15:00:00Z");
  private final Instant end1 = Instant.parse("2024-01-15T16:00:00Z");

  private final Event event1 = new CalendarEvent("Event 1", start1, end1, "", "", false, null);

  /**
   * Setup to use before every test.
   */
  @Before
  public void setUp() {
    repository = new InMemoryEventRepository();
  }

  @Test
  public void testEventConstructorEndBeforeStart() {
    Instant endBeforeStart = start1.minus(1, ChronoUnit.HOURS);
    assertThrows(IllegalArgumentException.class, () -> {
      new CalendarEvent("Test", start1, endBeforeStart, "", "", false, null);
    });
  }

  @Test
  public void testEventEqualsLogic() {
    Event event1Copy = new CalendarEvent("Event 1", start1, end1, "Desc", "Loc", true, "s1");
    assertTrue("Two identical events should be equal", event1.equals(event1Copy));
    assertFalse("An event should not equal null", event1.equals(null));
  }

  @Test
  public void testAddEvent() throws ConflictException {
    repository.addEvent(event1);
    List<Event> events = repository.findEventsBetween(start1, end1.plusNanos(1));
    assertEquals(1, events.size());
    assertEquals("Event 1", events.get(0).getSubject());
  }

  @Test
  public void testAddEventConflict() throws ConflictException {
    repository.addEvent(event1);

    Event event1Copy = new CalendarEvent("Event 1", start1, end1, "Desc", "Loc", true, "s1");

    assertThrows(ConflictException.class, () -> {
      repository.addEvent(event1Copy);
    });

    List<Event> events = repository.getAllEvents();
    assertEquals(1, events.size());
  }

  @Test
  public void testFindEventsBetween() throws ConflictException {
    repository.addEvent(event1);
    Instant before = start1.minus(1, ChronoUnit.HOURS);
    Instant after = end1.plus(1, ChronoUnit.HOURS);

    List<Event> events = repository.findEventsBetween(before, after);
    assertEquals(1, events.size());

    List<Event> noEvents = repository.findEventsBetween(after, after.plus(1, ChronoUnit.HOURS));
    assertEquals(0, noEvents.size());

    List<Event> noEventsStart = repository.findEventsBetween(before, start1);
    assertEquals(0, noEventsStart.size());
  }

  @Test
  public void testFindUniqueEventNullEnd() throws ConflictException {
    repository.addEvent(event1);
    Event found = repository.findUniqueEvent("Event 1", start1, null);
    assertNotNull(found);
    assertEquals(event1, found);
  }

  @Test
  public void testFindUniqueEventNotFound() {
    Event notFound = repository.findUniqueEvent("Event 1", start1, end1);
    assertNull(notFound);
  }

  @Test
  public void testFindUniqueEventWithEndTime() throws ConflictException {
    repository.addEvent(event1);
    Event found = repository.findUniqueEvent("Event 1", start1, end1);
    assertNotNull(found);
    assertEquals(event1, found);
  }

  @Test
  public void testFindUniqueEventSeriesFindsFirst() throws ConflictException {
    Event event2 = new CalendarEvent("Event 2", start1, end1, "", "", false, null);
    repository.addEvent(event1);
    repository.addEvent(event2);

    Event found = repository.findUniqueEvent("Event 2", start1, end1);
    assertNotNull(found);
    assertEquals(event2, found);
  }

  @Test
  public void testAddEventSeries() throws ConflictException {
    Event seriesEvent = new CalendarEvent("Series", start1, end1, "", "", false, "series1");
    repository.addEvent(seriesEvent);

    Event found = repository.findUniqueEvent("Series", start1, end1);
    assertNotNull(found);

    assertEquals(1, repository.getAllEvents().size());
  }

  @Test
  public void testUpdateEventSeriesChange() throws ConflictException {
    Event seriesEvent = new CalendarEvent("Series", start1, end1, "", "", false, "series1");
    repository.addEvent(seriesEvent);
    Event originalState = seriesEvent.copy();

    seriesEvent.setSeriesId("series2");
    repository.updateEvent(seriesEvent, originalState);

    Event seriesEvent2 = new CalendarEvent("Series 2", start1.plus(1, ChronoUnit.DAYS),
        end1.plus(1, ChronoUnit.DAYS),
        "", "", false, "series1");
    repository.addEvent(seriesEvent2);

    assertEquals(2, repository.getAllEvents().size());
  }

  @Test
  public void testUpdateEventConflict() throws ConflictException {
    repository.addEvent(event1);

    Instant start2 = start1.plus(2, ChronoUnit.HOURS);
    Instant end2 = end1.plus(2, ChronoUnit.HOURS);
    Event event3 = new CalendarEvent("Event 3", start2, end2, "", "", false, null);
    repository.addEvent(event3);

    Event event3Update = event3.copy();
    final Event originalEvent3 = event3.copy();
    event3Update.setStart(start1);
    event3Update.setEnd(end1);
    event3Update.setSubject("Event 1");

    assertThrows(ConflictException.class, () -> {
      repository.updateEvent(event3Update, originalEvent3);
    });

    List<Event> events = repository.findEventsBetween(start2, end2);
    assertEquals(1, events.size());
    assertEquals("Event 3", events.get(0).getSubject());
  }

  @Test
  public void testAdjacentEvents() throws ConflictException {
    Event event1 = new CalendarEvent("Event 1", start1, end1, "", "", false, null);
    Event event2 = new CalendarEvent("Event 2", end1, end1.plus(1, ChronoUnit.HOURS),
        "", "", false, null);

    repository.addEvent(event1);
    repository.addEvent(event2);

    List<Event> events = repository.getAllEvents();
    assertEquals(2, events.size());
  }

  @Test
  public void testFindEventsBetweenSameStartEnd() {
    List<Event> events = repository.findEventsBetween(start1, start1);
    assertEquals(0, events.size());
  }

  @Test
  public void testFindEventsBetweenEndBeforeStart() {
    List<Event> events = repository.findEventsBetween(end1, start1);
    assertEquals(0, events.size());
  }

  @Test
  public void testSeriesIdUniqueness() throws ConflictException {
    Event series1Event1 = new CalendarEvent("Series 1", start1, end1, "", "", false, "series1");
    Event series1Event2 = new CalendarEvent("Series 1", start1.plus(1, ChronoUnit.DAYS),
        end1.plus(1, ChronoUnit.DAYS), "", "", false, "series1");
    Event series2Event1 = new CalendarEvent("Series 2", start1.plus(2, ChronoUnit.DAYS),
        end1.plus(2, ChronoUnit.DAYS), "", "", false, "series2");

    repository.addEvent(series1Event1);
    repository.addEvent(series1Event2);
    repository.addEvent(series2Event1);

    assertEquals("series1", series1Event1.getSeriesId());
    assertEquals("series1", series1Event2.getSeriesId());
    assertEquals("series2", series2Event1.getSeriesId());
  }

  @Test
  public void testRepositoryLargeDataset() throws ConflictException {
    for (int i = 0; i < 500; i++) {
      Instant eventStart = start1.plus(i * 2, ChronoUnit.HOURS);
      Instant eventEnd = eventStart.plus(1, ChronoUnit.HOURS);
      Event event = new CalendarEvent("Event " + i, eventStart, eventEnd, "", "", false, null);
      repository.addEvent(event);
    }

    List<Event> allEvents = repository.getAllEvents();
    assertEquals(500, allEvents.size());
  }

  @Test
  public void testUpdateEventSeriesConflict() throws ConflictException {
    Event seriesEvent = new CalendarEvent("Series", start1, end1, "", "", false, "seriesA");
    repository.addEvent(seriesEvent);

    Instant start2 = start1.plus(2, ChronoUnit.HOURS);
    Instant end2 = end1.plus(2, ChronoUnit.HOURS);
    Event conflictEvent = new CalendarEvent("Conflict", start2, end2, "", "", false, null);
    repository.addEvent(conflictEvent);

    final Event originalState = seriesEvent.copy();
    Event seriesEventUpdate = seriesEvent.copy();
    seriesEventUpdate.setStart(start2);
    seriesEventUpdate.setEnd(end2);
    seriesEventUpdate.setSubject("Conflict");

    assertThrows(ConflictException.class, () -> {
      repository.updateEvent(seriesEventUpdate, originalState);
    });

    List<Event> events = repository.findEventsBetween(start1, end1);
    assertEquals(1, events.size());
    assertEquals("Series", events.get(0).getSubject());
  }

  @Test
  public void testUpdateEventSeriesUpdate() throws ConflictException {
    Event seriesEvent = new CalendarEvent("Series Old", start1, end1, "", "", false, "seriesOld");
    repository.addEvent(seriesEvent);
    Event originalState = seriesEvent.copy();

    Event seriesEventUpdate = seriesEvent.copy();
    seriesEventUpdate.setSubject("Series New");

    repository.updateEvent(seriesEventUpdate, originalState);

    List<Event> events = repository.getAllEvents();
    assertEquals(1, events.size());
    assertEquals("Series New", events.get(0).getSubject());
  }
}