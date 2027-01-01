

# Contributing to OpenWorld

Thank you for your interest in contributing to **OpenWorld**! Contributions of all kinds are welcome, including bug reports, feature suggestions, documentation improvements, and code contributions.

## 1. Before You Contribute

Before submitting a contribution:

- Read the [README](README.md) to understand the project.
- Check existing [Issues](https://github.com/agastya279/OpenWorld/issues) and [Discussions](https://github.com/agastya279/OpenWorld/discussions).
- Make sure your proposed changes fit the project's direction.
- For major changes, open a Discussion first to discuss your idea.

## 2. Reporting Bugs

If you find a bug:

1. Check whether it has already been reported.
2. Open a new GitHub Issue.
3. Give the issue a clear and descriptive title.
4. Include:
   - A description of the problem.
   - Steps to reproduce it.
   - Expected behaviour.
   - Actual behaviour.
   - Java version and operating system.
   - Screenshots or error messages, if available.

Please avoid including personal information in bug reports.

## 3. Suggesting Features

Feature suggestions are welcome!

When proposing a feature, explain:

- What the feature does.
- Why it would benefit OpenWorld.
- How it could work.
- Any potential limitations or considerations.

Use GitHub Discussions for initial ideas and proposals.

## 4. Development Setup

### Requirements

- Java Development Kit (JDK) 17 or newer.
- Git.
- A Java-compatible IDE or code editor.

OpenWorld is developed using JDK 25 and does not require external Java dependencies.

### Clone the Repository

```bash
git clone https://github.com/agastya279/OpenWorld.git
cd OpenWorld
```

### Build the Project

```bash
mkdir -p bin
javac -d bin $(find src -name "*.java")
```

### Run the Game

```bash
java -cp bin openworld.Main
```

### Run Tests

```bash
./test.sh
```

## 5. Making Changes

When contributing code:

- Keep changes focused and understandable.
- Follow the existing Java coding style.
- Use descriptive class, method, and variable names.
- Avoid unnecessary external dependencies.
- Preserve existing game mechanics unless a change is intentional.
- Consider performance when modifying world generation, rendering, or chunk management.
- Test changes before submitting them.

## 6. Submitting a Pull Request

1. Fork the repository.
2. Create a branch for your changes.
3. Make your changes.
4. Build and test the project.
5. Commit your changes with a descriptive message.
6. Push your branch to your fork.
7. Open a Pull Request against the main repository.

Include the following in your Pull Request:

- A clear description of the changes.
- The reason for the changes.
- Any related issue numbers.
- Screenshots or recordings for visual changes, if applicable.
- Testing performed.

Please keep Pull Requests focused on one main improvement whenever possible.

## 7. Commit Messages

Use clear and descriptive commit messages.

Examples:

```text
Add new desert structures
Fix player movement collision
Improve inventory interface
Update crafting recipes
Fix world generation issue
```

## 8. Code Quality

Contributions should:

- Compile successfully.
- Avoid introducing unnecessary warnings or errors.
- Handle unexpected situations appropriately.
- Avoid breaking existing functionality.
- Keep the code readable and maintainable.

## 9. Security Vulnerabilities

**Do not report security vulnerabilities through public Issues or Discussions.**

Please follow the instructions in [SECURITY.md](SECURITY.md) for responsible vulnerability reporting.

## 10. Community Guidelines

All contributors are expected to follow the project's [Code of Conduct](CODE_OF_CONDUCT.md).

Be respectful, constructive, and considerate when communicating with other contributors.

## 11. Questions

If you need help or have questions about contributing:

- Start a conversation in [GitHub Discussions](https://github.com/agastya279/OpenWorld/discussions).
- Check the [README](README.md).
- Review the project's [SUPPORT.md](SUPPORT.md).

---

Thank you for helping make **OpenWorld** better! 🌍

**— Agastya Naik**  
Maintainer of OpenWorld

