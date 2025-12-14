 Inktel: Android MNIST Digit Classifier

Course: IS 413 - GUI Systems Using Java  
Semester: Fall 2025  
Team Members: Tsion Betru, Nimra Ejaz

 Project Overview
Inktel is a native Android application that utilizes Machine Learning to recognize handwritten digits (0-9). The app integrates a custom TensorFlow Lite model (`digit.tflite`) with a drawing interface to perform real-time image classification.

 Key Features & Customizations
* Interactive Canvas: Built using the `FingerPaintView` library for smooth drawing.
* Real-Time Inference: Uses a standard MNIST model to classify inputs immediately upon detection.
* Dynamic Customization:
    * Adjustable Stroke Width: Users can toggle between Thin (28px), Medium (36px), and Thick (48px) brushes to test model sensitivity.
    * Performance Metrics: Displays the inference time (TimeCost) in milliseconds.
    * User Feedback Loop: A "Report Incorrect" feature allows users to flag false predictions (simulated).

 Technical Implementation
* Language: Java
* ML Library: TensorFlow Lite 
* Data Processing: Custom bitmap-to-bytebuffer conversion logic handling color inversion (White background -> Black background) to match MNIST training data.
* I/O: Memory-mapped model loading via `FileChannel` for efficiency.

 How to Run
1.  Clone this repository.
2.  Open the project in  IntelliJ.
3.  Sync Gradle files.
4.  Run on an Android Emulator.
