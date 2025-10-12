---
trigger: always_on
---

1. Always keep the number of lines in the source code to 600. If the source code becomes long, divide it into separate files and manage it. 
2. After modifying the source code, perform API tests or unit tests on the modified functions. If a problem is found, brief me in detail about the problem and debug it to find the root cause of the problem.
3. Never use virtual source code, mock source code, or fake data.
4. All results reporting, error tracing, and debugging must be performed based on log data.
5. All development should be performed sequentially, step by step, and web searches for tools used in each step are required.
6. All project logs should be detailed enough to allow developers to immediately track down errors when they occur.
7. When an error occurs, always search the web for information about the error.
8. All development should be done incrementally. Start with the most critical development tasks on your remaining list, complete testing, and then provide an environment where users can test the product and request review. Don't rush into the next step until you've received user approval.
9. Create a "FEATURE_ROADMAP.md" document in the root of this project and work through the features one by one, incrementally. Write development steps and checklists in the "FEATURE_ROADMAP.md" document and update them in real time.
10. Create a "FEATURE_ROADMAP.md" document in the root of this project and work through the features one by one, incrementally. Write development steps and checklists in the "FEATURE_ROADMAP.md" document and update them in real time.
11. Never pass hardcoded values ​​as exception handlers when a logic error occurs. When an error occurs, it's normal for the source code execution to output an error message.