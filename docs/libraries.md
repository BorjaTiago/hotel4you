# External libraries

Every external library that the application or its tests use is listed here (RNF-11, Q-14). Add a row before you add a library to the build file.

The versions match `pom.xml`.

| Name | Version | Used by | Reason | Rejected option |
|------|---------|---------|--------|-----------------|
| JavaFX | 21.0.5 | `gui` | The statement recommends a JavaFX GUI (RNF-06, Q-22). | Swing: older and less flexible. |
| Microsoft JDBC Driver for SQL Server (`mssql-jdbc`) | 12.10.0.jre11 | `data` | The statement requires SQL Server (RNF-12). Java needs a driver to connect. This is the official Microsoft driver. | jTDS: not maintained. |
| BCrypt (`at.favre.lib:bcrypt`) | 0.10.2 | `service` (`AuthService`) | The statement asks that passwords are saved encrypted (RNF-02). BCrypt makes a salted one-way hash. Cost 12, version `$2a$`. Long passwords are first hashed with SHA-512 by the library, so no password length limit is needed. | jBCrypt: not maintained. Spring Security Crypto: adds the Spring libraries. PBKDF2 in the JDK: more own code. Argon2: needs a native library. |
| Jackson (`com.fasterxml.jackson.dataformat:jackson-dataformat-xml`) | 2.18.2 | `service` (`XmlStockFileReader`, `JsonStockFileReader`, `OrderDocument`) | The statement update of 2026-11-06 asks to import supplier JSON files (RF-28, H4Y-84), and the supplier XML files use the same Order structure. Jackson reads both formats into one declarative model, `OrderDocument`, so there is one description of the Order file and no code that walks the XML DOM or the JSON tree by hand. This replaces Gson (JSON) plus the JDK DOM parser (XML). The code is shorter and a new field, for example for the price or VAT stories, is one line in the model. The jar brings `jackson-databind`, `jackson-core`, `jackson-annotations` and the Woodstox XML parser. The XML reader turns off DOCTYPE and external entities, and the JSON reader refuses text after the value. | Gson plus the JDK DOM parser: two ways to read the same structure and a lot of hand code. `org.json`: no mapping to Java objects. A hand-written parser: more code and more bugs. |
| JUnit | 5.11.3 | Tests only | The statement requires JUnit tests (RNF-10). | None: the statement names JUnit. |

Created by: jmbcruz. Updated by: BorjaTiago. AI use: Cursor agent, Claude Opus 5.5, 2026-10-16; docs-updater, Claude Code (claude-haiku-5-5), 2026-10-16; docs agent, Claude Code (claude-haiku-5-5), 2026-10-17; H4Y-84 JSON stock import docs by Claude Code (claude-opus-5-5), 2026-11-12; H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27; backend, Copilot (gemini-4-neon), 2026-12-14. Reviewed by: pending.
