package com.example.inktel;

import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nex3z.fingerpaintview.FingerPaintView;
import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

public class MainActivity extends AppCompatActivity {

    private final String TAG = "Inktel";
    private final String MODEL_NAME = "digit.tflite";

    private Interpreter interpreter;
    private ByteBuffer imageData;

    // MNIST is 28x28. 4 bytes per float.
    private static final int WIDTH = 28;
    private static final int HEIGHT = 28;
    private static final int MODEL_INPUT_SIZE = 4 * WIDTH * HEIGHT;

    // UI Widgets
    private FingerPaintView fpv;
    private TextView tvPrediction, tvProbability, tvTimeCost;
    private Button btnClear, btnDetect, btnBadPrediction;
    private RadioGroup rgStroke;

    // Paint object for drawing settings
    private Paint paint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        fpv = findViewById(R.id.fpv_paint);
        tvPrediction = findViewById(R.id.tv_prediction);
        tvProbability = findViewById(R.id.tv_probability);
        tvTimeCost = findViewById(R.id.tv_timecost);
        btnClear = findViewById(R.id.btn_clear);
        btnDetect = findViewById(R.id.btn_detect);
        btnBadPrediction = findViewById(R.id.btn_bad_prediction);
        rgStroke = findViewById(R.id.rg_stroke);

        // Setup the pen configuration (from FingerPaint HW)
        paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(28); // Default to Thin
        paint.setColor(Color.BLACK);
        fpv.setPen(paint);

        // Load the TFLite model (from MappedByteBuffer lecture)
        try {
            interpreter = new Interpreter(loadModelFile(MODEL_NAME));
            Log.d(TAG, "Model loaded successfully");
        } catch (IOException e) {
            Log.e(TAG, "Error loading model", e);
            tvPrediction.setText("Error loading model");
            btnDetect.setEnabled(false);
        }

        setupListeners();
    }

    private void setupListeners() {
        // Clear Button logic
        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fpv.clear();
                tvPrediction.setText("Prediction: --");
                tvProbability.setText("Probability: --");
                tvTimeCost.setText("TimeCost: -- ms");
                btnBadPrediction.setVisibility(View.INVISIBLE);
            }
        });

        // Detect Button Logic (Main Inference Pipeline)
        btnDetect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long startTime = System.currentTimeMillis();

                // 1. Export Bitmap from FingerPaintView
                Bitmap originalBitmap = fpv.exportToBitmap();

                // 2. Scale Bitmap to 28x28 (Required for MNIST)
                Bitmap scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, WIDTH, HEIGHT, true);

                // 3. Convert Bitmap to ByteBuffer using ProjectPlan logic
                convertBitmapToByteBuffer(scaledBitmap);

                // 4. Run Inference
                float[][] output = new float[1][10]; // 10 classes for digits 0-9
                interpreter.run(imageData, output);

                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;

                // 5. Process and Display Results
                int predictedDigit = getMaxIndex(output[0]);
                float probability = output[0][predictedDigit];

                tvPrediction.setText("Prediction: " + predictedDigit);
                tvProbability.setText("Probability: " + String.format("%.4f", probability));
                tvTimeCost.setText("TimeCost: " + duration + " ms");

                // Allow user to give feedback
                btnBadPrediction.setVisibility(View.VISIBLE);
            }
        });

        // Stroke Width RadioButtons
        rgStroke.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.radio_thin) {
                    paint.setStrokeWidth(28);
                } else if (checkedId == R.id.radio_medium) {
                    paint.setStrokeWidth(36);
                } else if (checkedId == R.id.radio_thick) {
                    paint.setStrokeWidth(48);
                }
                fpv.setPen(paint);
            }
        });

        // Feedback Button (Customization)
        btnBadPrediction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Log the feedback for tracking purposes
                Log.d(TAG, "User feedback: Prediction flagged as incorrect");
                Toast.makeText(MainActivity.this, "Feedback received. Thank you.", Toast.LENGTH_SHORT).show();
                btnBadPrediction.setVisibility(View.INVISIBLE);
            }
        });
    }

    // Converts bitmap to ByteBuffer using explicit 0/1 logic from Project Plan
    private void convertBitmapToByteBuffer(Bitmap bmp) {
        imageData = ByteBuffer.allocateDirect(MODEL_INPUT_SIZE);
        imageData.order(ByteOrder.nativeOrder());
        imageData.rewind();

        int[] pixels = new int[WIDTH * HEIGHT];
        bmp.getPixels(pixels, 0, bmp.getWidth(), 0, 0, bmp.getWidth(), bmp.getHeight());

        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];

            // Logic from Project Plan Processing Steps:
            // If pixel is -1 (White), assume 0. Otherwise (Black), assume 1.
            float normalizedValue;
            if (pixel == -1) {
                normalizedValue = 0.0f;
            } else {
                normalizedValue = 1.0f;
            }

            imageData.putFloat(normalizedValue);
        }
    }

    // Memory Maps the model file from Assets
    private MappedByteBuffer loadModelFile(String fileName) throws IOException {
        AssetFileDescriptor fd = this.getAssets().openFd(fileName);
        FileInputStream inputStream = new FileInputStream(fd.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fd.getStartOffset();
        long declaredLength = fd.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    // Helper to find the index with the highest probability
    private int getMaxIndex(float[] probabilities) {
        int maxIndex = -1;
        float maxProb = -1.0f;
        for (int i = 0; i < probabilities.length; i++) {
            if (probabilities[i] > maxProb) {
                maxProb = probabilities[i];
                maxIndex = i;
            }
        }
        return maxIndex;
    }
}