package shell;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class InputExecutor {

    public void execute(String input) {
        if (input == null || input.isBlank()) {
            return;
        }

        List<String> args = parseInput(input);

        if (args.isEmpty()) {
            return;
        }

        String command = args.get(0);

        File executable = findExecutable(command);

        if (executable == null) {
            System.out.println(command + ": command not found");
            return;
        }

        try {
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.inheritIO();

            Process process = pb.start();
            process.waitFor();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private File findExecutable(String command) {
        String pathEnv = System.getenv("PATH");

        if (pathEnv == null) {
            return null;
        }

        String[] paths = pathEnv.split(File.pathSeparator);

        for (String path : paths) {
            File file = new File(path, command);

            if (file.exists() && file.canExecute()) {
                return file;
            }
        }

        return null;
    }

    public List<String> parseInput(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuote = false;

        for (char c : input.toCharArray()) {

            if (c == '\'') {
                inSingleQuote = !inSingleQuote;
                continue;
            }

            if (c == ' ' && !inSingleQuote) {
                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            current.append(c);
        }

        if (current.length() > 0) {
            args.add(current.toString());
        }

        return args;
    }
}