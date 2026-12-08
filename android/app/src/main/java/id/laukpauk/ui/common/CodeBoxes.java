package id.laukpauk.ui.common;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.widget.EditText;

/**
 * Makes a row of one-digit boxes act as one code input: typing moves to the next box, Backspace in an empty box
 * goes back, and a pasted or autofilled code (several digits arriving in one box) spreads over the boxes from there.
 */
public final class CodeBoxes {

    private final EditText[] boxes;
    private boolean spreading;
    private Runnable onChanged;

    private CodeBoxes(EditText[] boxes) {
        this.boxes = boxes;
    }

    public static CodeBoxes bind(EditText... boxes) {
        CodeBoxes code = new CodeBoxes(boxes);
        for (int i = 0; i < boxes.length; i++) {
            final int index = i;
            // typing into a filled box replaces its digit
            boxes[i].setSelectAllOnFocus(true);
            boxes[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (!code.spreading) {
                        code.spread(index, s.toString());
                    }
                }
            });
            boxes[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN
                        && boxes[index].length() == 0 && index > 0) {
                    code.spreading = true;
                    boxes[index - 1].setText("");
                    code.spreading = false;
                    boxes[index - 1].requestFocus();
                    code.changed();
                    return true;
                }
                return false;
            });
        }
        return code;
    }

    /** The digits that fit from {@code start} on, out of {@code text} (anything else is dropped). */
    static String digits(String text, int start, int count) {
        String digits = text == null ? "" : text.replaceAll("\\D", "");
        return digits.length() > count - start ? digits.substring(0, count - start) : digits;
    }

    private void spread(int start, String text) {
        String digits = digits(text, start, boxes.length);
        spreading = true;
        if (digits.isEmpty()) {
            boxes[start].setText("");
        }
        for (int i = 0; i < digits.length(); i++) {
            boxes[start + i].setText(String.valueOf(digits.charAt(i)));
            boxes[start + i].setSelection(1);
        }
        spreading = false;
        if (!digits.isEmpty()) {
            boxes[Math.min(start + digits.length(), boxes.length - 1)].requestFocus();
        }
        changed();
    }

    private void changed() {
        if (onChanged != null) {
            onChanged.run();
        }
    }

    public void setOnChanged(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    /** The digits entered so far, in order. */
    public String code() {
        StringBuilder sb = new StringBuilder();
        for (EditText box : boxes) {
            sb.append(box.getText());
        }
        return sb.toString();
    }

    public boolean isComplete() {
        return code().length() == boxes.length;
    }

    public void clear() {
        spreading = true;
        for (EditText box : boxes) {
            box.setText("");
        }
        spreading = false;
        boxes[0].requestFocus();
        changed();
    }
}
