import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import calendar.view.EventViewData;
import java.time.Instant;
import org.junit.Test;

/**
 * Unit tests for EventViewData.
 */
public class EventViewDataTest {

  @Test
  public void testConstructorAndGetters() {
    String subject = "Meeting";
    Instant start = Instant.now();
    Instant end = start.plusSeconds(3600);
    String description = "Discuss project";
    String location = "Room 101";
    boolean isPrivate = true;
    String seriesId = "series123";
    boolean isSeries = true;

    EventViewData data = new EventViewData(subject, start, end, description, location, isPrivate,
        seriesId, isSeries);

    assertEquals(subject, data.getSubject());
    assertEquals(start, data.getStart());
    assertEquals(end, data.getEnd());
    assertEquals(description, data.getDescription());
    assertEquals(location, data.getLocation());
    assertTrue(data.isPrivate());
    assertEquals(seriesId, data.getSeriesId());
    assertTrue(data.isSeries());
  }

  @Test
  public void testConstructorWithNulls() {
    EventViewData data = new EventViewData(null, null, null, null, null, false, null, false);

    assertNull(data.getSubject());
    assertNull(data.getStart());
    assertNull(data.getEnd());
    assertNull(data.getDescription());
    assertNull(data.getLocation());
    assertFalse(data.isPrivate());
    assertNull(data.getSeriesId());
    assertFalse(data.isSeries());
  }
}
