# XML–JSON (XSD) Converter

A web application that simplifies data exchange between XML, JSON and YAML, with XML syntax checking and optional XSD validation.

## Features
- Conversion between XML, JSON and YAML
- Syntax checking
- Optional XSD validation
- Open files, download or copy the result, swap and clear

## Technologies
Java 17, Spring Boot 3.5, Jackson (JSON and YAML), Java XML APIs (DOM and XSD validation), HTML, CSS, JavaScript.

## Structure
```
converter/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/converter/
    │   ├── App.java                 starts the application
    │   ├── ConvertController.java   REST endpoint
    │   └── ConvertService.java      conversion and validation
    └── resources/static/
        ├── index.html
        ├── style.css
        └── script.js
```

## Run
Requirements: JDK 17 or later and Maven.

```bash
mvn spring-boot:run
```
Open http://localhost:8080.

To build a JAR:
```bash
mvn package
java -jar target/converter-1.0.0.jar
```

## How to use
1. Choose the source and target formats.
2. Paste a document or open a file.
3. Optionally, add an XSD schema.
4. Click **Convert** or **Check syntax**.

## API
`POST /api/convert`

```json
{ "input": "<note><to>simo</to></note>", "from": "xml", "to": "json", "xsd": "" }
```
- `from`: `xml`, `json` or `yaml`
- `to`: `xml`, `json`, `yaml` or `check`
- Success (200): `{ "output": "..." }`
- Error (400): `{ "error": "..." }`

## Quick test with curl
These commands use Bash syntax (for example, Git Bash on Windows).

XML to JSON:
```bash
curl -X POST http://localhost:8080/api/convert \
  -H "Content-Type: application/json" \
  -d '{"input":"<student><name>Simo</name></student>","from":"xml","to":"json","xsd":""}'
```
JSON to XML:
```bash
curl -X POST http://localhost:8080/api/convert \
  -H "Content-Type: application/json" \
  -d '{"input":"{\"student\":{\"name\":\"Simo\"}}","from":"json","to":"xml","xsd":""}'
```

## Testing checklist
- Valid XML, JSON and YAML documents
- Invalid XML and invalid JSON
- XML that matches an XSD, and XML that does not
- Empty input
- Reverse conversion with the Swap button

## Conversion rules
| XML | JSON |
|---|---|
| Attribute `id="1"` | `"@id": "1"` |
| Text beside attributes or child elements | `"#text"` |
| Repeated elements | Array |

If the JSON or YAML does not have a single top-level key with a non-array value, the XML root is named `root`. Items of a top-level array are named `item`.

## XSD validation
The schema is applied only when you provide one, and only when XML is the source or the target.

## Test examples
**Valid JSON to XML**
```json
{ "course": { "@code": "XML101", "title": "XML and JSON", "topic": ["XSD", "Conversion"] } }
```
**Invalid XML (should show an error)**
```xml
<students><student></students>
```

## Limitations
- XML comments are not kept.
- The order of mixed text and tags is not kept.
- XML values become strings in JSON.
- A JSON key that is not a valid XML name (for example, one with a space) causes an error.
- DOCTYPE declarations are rejected for security.
