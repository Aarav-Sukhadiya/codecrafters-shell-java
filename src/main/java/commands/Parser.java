package commands;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Parser {

    public static List<String> parseArgs(String input) {
        List<String> args = new ArrayList<>();

        Pattern pattern = Pattern.compile("\"([^\"]*)\"|'([^']*)'|([^\\s\"']+)");
        Matcher matcher = pattern.matcher(input);

        while (matcher.find()) {
            if (matcher.group(1) != null) {
                args.add(matcher.group(1));
            } else if (matcher.group(2) != null) {
                args.add(matcher.group(2));
            } else {
                args.add(matcher.group(3));
            }
        }

        return args;
    }

    public static Command parseCommand(String command) {
        return switch (command) {
            case "cd" -> new Cd();
            case "echo" -> new Echo();
            case "exit" -> new Exit();
            case "pwd" -> new Pwd();
            case "type" -> new Type();
            default -> {
                String[] paths = System.getenv("PATH").split(":");

                for (String path : paths) {
                    File file = new File(path, command);

                    if (file.exists() && file.canExecute()) {
                        yield new Program(file);
                    }
                }

                yield new CommandNotFound();
            }
        };
    }
}