package com.docgen.docgen_cli;

import com.docgen.docgen_cli.commands.GenerateCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
		name = "docgen",
		mixinStandardHelpOptions = true,
		version = "1.0",
		description = "AI-powered Spring Boot Documentation CLI Tool",
		subcommands = {GenerateCommand.class}
)
public class DocgenCliApplication implements Runnable {

	public static void main(String[] args) {
		int exitCode = new CommandLine(new DocgenCliApplication()).execute(args);
		System.exit(exitCode);
	}

	@Override
	public void run() {
		System.out.println("Welcome to DocGen CLI! Use 'docgen generate-docs --path <project-path>' to get started.");
	}
}