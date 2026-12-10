import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Archivo {
    public List<String> leer(Path entrada) throws IOException {
        return Files.readAllLines(entrada);
    }
}
