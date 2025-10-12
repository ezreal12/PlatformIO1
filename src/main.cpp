/*
 * M5Stack Core3 + LLM Module - Text Assistant Example
 * 
 * This example demonstrates how to use the LLM Module with M5Stack Core3
 * to create a simple text-based assistant that can answer questions.
 */

#include <Arduino.h>
#include <M5Unified.h>
#include <M5ModuleLLM.h>

M5ModuleLLM module_llm;
String llm_work_id;

void setup()
{
    // Initialize M5Stack Core3
    M5.begin();
    M5.Display.setTextSize(2);
    M5.Display.setTextScroll(true);
    M5.Display.println("M5Stack Core3 + LLM Module");
    M5.Display.println("Initializing...");

    /* Initialize module serial port */
    // For CoreS3, use Port C (GPIO 18 = RX, GPIO 17 = TX)
    int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);
    int txd = M5.getPin(m5::pin_name_t::port_c_txd);
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);

    /* Initialize LLM module */
    module_llm.begin(&Serial2);

    /* Check if module is connected */
    M5.Display.println("Checking LLM Module...");
    while (1) {
        if (module_llm.checkConnection()) {
            M5.Display.println("LLM Module connected!");
            break;
        }
        delay(1000);
    }

    /* Reset LLM Module */
    M5.Display.println("Resetting LLM Module...");
    module_llm.sys.reset();
    delay(2000);

    /* Setup LLM and save work ID */
    M5.Display.println("Setting up LLM...");
    llm_work_id = module_llm.llm.setup();
    
    if (llm_work_id.length() > 0) {
        M5.Display.println("LLM ready! Work ID: ");
        M5.Display.println(llm_work_id);
    } else {
        M5.Display.println("ERROR: Failed to setup LLM");
    }
    
    delay(1000);
    M5.Display.clear();
    M5.Display.setCursor(0, 0);
    M5.Display.println("=== LLM Assistant Ready ===");
    M5.Display.println();
}

void loop()
{
    /* Example: Ask simple math questions */
    static int question_number = 0;
    question_number++;
    
    std::string question;
    
    // Alternate between different types of questions
    switch (question_number % 3) {
        case 0:
            question = "What is " + std::to_string(question_number) + " + " + 
                      std::to_string(question_number) + " equal to?";
            break;
        case 1:
            question = "Tell me a fun fact about the number " + std::to_string(question_number);
            break;
        case 2:
            question = "What is the square of " + std::to_string(question_number) + "?";
            break;
    }

    // Display question
    M5.Display.setTextColor(TFT_GREEN);
    M5.Display.printf("Q%d: %s\n", question_number, question.c_str());
    
    // Display answer
    M5.Display.setTextColor(TFT_YELLOW);
    M5.Display.print("A: ");

    /* Send question to LLM and wait for result */
    module_llm.llm.inferenceAndWaitResult(llm_work_id, question.c_str(), [](String& result) {
        /* Display result on screen */
        M5.Display.print(result);
    });

    M5.Display.println();
    M5.Display.println("---");

    // Wait before next question
    delay(3000);
    
    // Clear screen every 5 questions to avoid clutter
    if (question_number % 5 == 0) {
        delay(2000);
        M5.Display.clear();
        M5.Display.setCursor(0, 0);
        M5.Display.println("=== LLM Assistant ===");
        M5.Display.println();
    }
}
