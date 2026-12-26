import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import calendar.utils.DateTimeUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.Test;

/**
 * Unit tests for DateTimeUtilTest.
 */
public class DateTimeUtilTest {

  @Test
  public void testParseDateValid() {
    LocalDate date = DateTimeUtil.parseDate("2025-11-23");
    assertEquals(LocalDate.of(2025, 11, 23), date);
  }

  @Test
  public void testParseDateInvalid() {
    assertThrows(IllegalArgumentException.class, () -> {
      DateTimeUtil.parseDate("2025/11/23");
    });
  }

  @Test
  public void testParseDateTimeIsoFormat() {
    LocalDateTime dt = DateTimeUtil.parseDateTime("2025-11-23T09:30");
    assertEquals(LocalDateTime.of(2025, 11, 23, 9, 30), dt);
  }

  @Test
  public void testParseDateTimeSpaceFormat() {
    LocalDateTime dt = DateTimeUtil.parseDateTime("2025-11-23 09:30");
    assertEquals(LocalDateTime.of(2025, 11, 23, 9, 30), dt);
  }

  @Test
  public void testParseDateTimeInvalid() {
    assertThrows(IllegalArgumentException.class, () -> {
      DateTimeUtil.parseDateTime("2025-11-23-09:30");
    });
  }
}
