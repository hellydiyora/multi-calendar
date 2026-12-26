import static org.junit.Assert.assertThrows;

import calendar.utils.FileExportUtil;
import java.io.IOException;
import org.junit.Test;

/**
 * Unit tests for FileExportUtil.
 */
public class FileExportUtilTest {

  @Test
  public void testSaveThrowsException() {
    String invalidFileName = "/invalid/path/to/file.csv";

    assertThrows(IOException.class, () -> {
      FileExportUtil.save(invalidFileName, "data");
    });
  }

  @Test(expected = IOException.class)
  public void testSaveIoException() throws IOException {
    FileExportUtil.save("/invalid/path/that/does/not/exist.csv", "test data");
  }

  @Test
  public void testSaveEmptyData() throws IOException {
    String tempFile = "test_empty.csv";
    FileExportUtil.save(tempFile, "");
    java.nio.file.Files.deleteIfExists(java.nio.file.Paths.get(tempFile));
  }

  @Test
  public void testSaveLargeData() throws IOException {
    StringBuilder largeData = new StringBuilder();
    for (int i = 0; i < 1000; i++) {
      largeData.append("Event ").append(i).append(",2025-01-01,10:00,11:00\n");
    }
    String tempFile = "test_large.csv";
    FileExportUtil.save(tempFile, largeData.toString());
    java.nio.file.Files.deleteIfExists(java.nio.file.Paths.get(tempFile));
  }
}
