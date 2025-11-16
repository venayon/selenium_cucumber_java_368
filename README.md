# UI Test: clientdelay (UITestingPlayground)

This project is a minimal Java 18 + Selenium 4.36 + Cucumber + Maven example.
It tests the button on: http://www.uitestingplayground.com/clientdelay

## Requirements
- Java 18 (JDK)
- Maven
- Chrome browser (or edit the driver initialization to use another browser)
- Selenium uses Selenium Manager to manage driver binaries automatically.

## Run
From project root:

```
mvn test
```

The test will open Chrome, navigate to the page, and click the "Button Appearing After Delay" using `WebElementUtils.safeClick`.
