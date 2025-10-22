import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class Parser {
  String commandName;
  String[] args;
  boolean isAppend = false;
  String redirectFile = null;

  private final Map<String, Integer> COMMANDS_LEAST_ARGS = new HashMap<>() {
    {
      put("pwd", 0);
      put("cd", 0);
      put("ls", 0);
      put("mkdir", 1);
      put("rmdir", 1);
      put("touch", 1);
      put("cp", 2);
      put("cp -r", 2);
      put("rm", 1);
      put("cat", 1);
      put("wc", 1);
      put("zip", 1);
      put("unzip", 1);
      put("exit", 0);
    }
  };

  public boolean parse(String input) {
    String[] splited = input.split("\\s+");
    this.commandName = splited[0];
    String[] args = Arrays.copyOfRange(splited, 1, splited.length);

    if (!COMMANDS_LEAST_ARGS.containsKey(this.commandName)) {
      throw new IllegalArgumentException("Unknown command: " + this.commandName);
    }

    if (this.commandName.equals("cp") && args.length > 2 && args[1].equals("-r")) {
      this.commandName = "cp -r";
      args = Arrays.copyOfRange(args, 1, args.length);
    }

    if (args[-2] == ">" || args[-2] == ">>") {
      this.redirectFile = args[-1];
      switch (args[-2]) {
        case ">" -> this.isAppend = false;
        case ">>" -> this.isAppend = true;
      }
      args = Arrays.copyOfRange(args, 0, args.length - 2);
    }

    if (COMMANDS_LEAST_ARGS.get(this.commandName) > args.length - 1) {
      throw new IllegalArgumentException("Not enough arguments for command: " + this.commandName);
    }
    return true;
  }

  public String getCommandName() {
    return commandName;
  }

  public String[] getArgs() {
    return args;
  }

  public boolean isAppend() {
    return isAppend;
  }

  public String getRedirectFile() {
    return redirectFile;
  }

  public boolean hasRedirection() {
    return redirectFile != null;
  }
}
