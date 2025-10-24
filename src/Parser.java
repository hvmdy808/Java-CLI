//import java.util.Arrays;
//import java.util.HashMap;
//import java.util.Map;
//
//public class Parser {
//  String commandName;
//  String[] args;
//  boolean isAppend = false;
//  String redirectFile = null;
//
//  private final Map<String, Integer> COMMANDS_LEAST_ARGS = new HashMap<>() {
//    {
//      put("pwd", 0);
//      put("cd", 0);
//      put("ls", 0);
//      put("mkdir", 1);
//      put("rmdir", 1);
//      put("touch", 1);
//      put("cp", 2);
//      put("cp -r", 2);
//      put("rm", 1);
//      put("cat", 1);
//      put("wc", 1);
//      put("zip", 1);
//      put("zip -r", 2);
//      put("unzip", 1);
//      put("exit", 0);
//    }
//  };
//
//  public boolean parse(String input) {
//    if (input == null || input.isEmpty()) {
//      return false;
//    }
//
//    String[] splited = input.split("\\s+");
//    this.commandName = splited[0];
//    String[] args = Arrays.copyOfRange(splited, 1, splited.length);
//
//    if (!COMMANDS_LEAST_ARGS.containsKey(this.commandName)) {
//      throw new IllegalArgumentException("Unknown command: " + this.commandName);
//    }
//
//    if (this.commandName.equals("cp") && args.length > 2 && args[0].equals("-r")) {
//      this.commandName = "cp -r";
//      args = Arrays.copyOfRange(args, 1, args.length);
//    }
//
//    if (this.commandName.equals("zip") && args.length > 2 && args[0].equals("-r")) {
//      this.commandName = "zip -r";
//      args = Arrays.copyOfRange(args, 1, args.length);
//    }
//
//
//    if (args.length >= 2 && (args[args.length - 2].equals(">") || args[args.length - 2].equals(">>"))) {
//      this.redirectFile = args[args.length - 1];
//      switch (args[args.length - 2]) {
//        case ">" -> this.isAppend = false;
//        case ">>" -> this.isAppend = true;
//      }
//      args = Arrays.copyOfRange(args, 0, args.length - 2);
//    }
//
//    if (COMMANDS_LEAST_ARGS.get(this.commandName) > args.length ) {
//      throw new IllegalArgumentException("Not enough arguments for command: " + this.commandName);
//    }
//    this.args = args;
//    return true;
//  }
//
//  public String getCommandName() {
//    return commandName;
//  }
//
//  public String[] getArgs() {
//    return args;
//  }
//
//  public boolean isAppend() {
//    return isAppend;
//  }
//
//  public String getRedirectFile() {
//    return redirectFile;
//  }
//
//  public boolean hasRedirection() {
//    return redirectFile != null;
//  }
//}
