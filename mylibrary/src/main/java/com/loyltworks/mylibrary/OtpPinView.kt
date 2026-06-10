package com.loyltworks.mylibrary
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class OtpPinView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private var otpLength = 4
    private var boxWidth = 48.dp
    private var boxHeight = 56.dp
    private var cornerRadius = 8.dp
    private var boxSpacing = 8.dp

    private var strokeColor = Color.GRAY
    private var selectedStrokeColor = Color.BLUE
    private var backgroundColor = Color.WHITE

    private var textColor = Color.BLACK
    private var textSizePx = 18f

    private var boxBgNormal: Drawable? = null
    private var boxBgSelected: Drawable? = null

    private val boxViews = mutableListOf<TextView>()
    private lateinit var hiddenEditText: EditText

    private var onOtpComplete: ((String) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER

        context.obtainStyledAttributes(attrs, R.styleable.OtpPinView).apply {

            boxBgNormal = getDrawable(R.styleable.OtpPinView_boxBackground)
            boxBgSelected = getDrawable(R.styleable.OtpPinView_boxBackgroundSelected)

            otpLength = getInt(R.styleable.OtpPinView_otpLength, otpLength)
            boxWidth = getDimension(R.styleable.OtpPinView_boxWidth, boxWidth)
            boxHeight = getDimension(R.styleable.OtpPinView_boxHeight, boxHeight)
            cornerRadius = getDimension(
                R.styleable.OtpPinView_boxCornerRadius, cornerRadius
            )

            boxSpacing = getDimension(
                R.styleable.OtpPinView_boxSpacing,
                boxSpacing
            )

            strokeColor = getColor(
                R.styleable.OtpPinView_boxStrokeColor, strokeColor
            )
            selectedStrokeColor = getColor(
                R.styleable.OtpPinView_boxStrokeSelectedColor,
                selectedStrokeColor
            )
            backgroundColor = getColor(
                R.styleable.OtpPinView_boxBackgroundColor, backgroundColor
            )

            textColor = getColor(R.styleable.OtpPinView_textColor, textColor)
            textSizePx = getDimension(R.styleable.OtpPinView_textSize, textSizePx)

            recycle()
        }

        buildView()
    }

    private fun buildView() {
        removeAllViews()
        boxViews.clear()

        repeat(otpLength) { index ->
            val tv = TextView(context).apply {
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx)
                background = normalDrawable()

                layoutParams = LayoutParams(
                    boxWidth.toInt(),
                    boxHeight.toInt()
                ).apply {
                    if (index != otpLength - 1) {
                        marginEnd = boxSpacing.toInt()
                    }
                }
            }
            boxViews.add(tv)
            addView(tv)
        }

        setupHiddenEditText()
    }

    private fun setupHiddenEditText() {
        hiddenEditText = EditText(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setTextColor(Color.TRANSPARENT)
            isCursorVisible = false
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(otpLength))
        }

        addView(hiddenEditText, LayoutParams(1, 1))

        setOnClickListener {
            hiddenEditText.requestFocus()
            showKeyboard()
        }

        hiddenEditText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val value = s?.toString().orEmpty()
                updateOtpUI(value)

                if (value.length == otpLength) {
                    onOtpComplete?.invoke(value)
                }
            }

            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {}
        })

        hiddenEditText.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_DEL &&
                event.action == KeyEvent.ACTION_DOWN
            ) {
                val txt = hiddenEditText.text.toString()
                if (txt.isNotEmpty()) {
                    hiddenEditText.setText(txt.dropLast(1))
                    hiddenEditText.setSelection(hiddenEditText.text.length)
                }
                true
            } else false
        }
    }

    fun addTextChangedListener(textWatcher: TextWatcher) {
        hiddenEditText.addTextChangedListener(textWatcher)
    }

    /* ---------- UI update ---------- */

    private fun updateOtpUI(value: String) {
        boxViews.forEachIndexed { index, tv ->
            tv.text = value.getOrNull(index)?.toString().orEmpty()
            tv.background =
                if (index == value.length) selectedDrawable()
                else normalDrawable()
        }
    }

    private fun normalDrawable(): Drawable =
        boxBgNormal?.mutate() ?: createDrawable(false)

    private fun selectedDrawable(): Drawable =
        boxBgSelected?.mutate() ?: createDrawable(true)

    private fun createDrawable(selected: Boolean): Drawable =
        GradientDrawable().apply {
            setColor(backgroundColor)
            cornerRadius = this@OtpPinView.cornerRadius
            setStroke(
                2.dp.toInt(),
                if (selected) selectedStrokeColor else strokeColor
            )
        }

    /* ---------- PUBLIC METHODS ---------- */

    fun getOtp(): String = hiddenEditText.text.toString()

    fun setOtp(value: String) {
        hiddenEditText.setText(value.take(otpLength))
        hiddenEditText.setSelection(hiddenEditText.text.length)
    }

    fun clearOtp() {
        hiddenEditText.setText("")
    }

    fun setOnOtpCompleteListener(listener: (String) -> Unit) {
        onOtpComplete = listener
    }

    /** 🔥 Runtime spacing change */
    fun setBoxSpacing(spacingPx: Float) {
        boxSpacing = spacingPx

        boxViews.forEachIndexed { index, view ->
            val params = view.layoutParams as LayoutParams
            params.marginEnd =
                if (index != otpLength - 1) spacingPx.toInt() else 0
            view.layoutParams = params
        }
    }

    private fun showKeyboard() {
        val imm = context.getSystemService(
            Context.INPUT_METHOD_SERVICE
        ) as InputMethodManager
        imm.showSoftInput(hiddenEditText, InputMethodManager.SHOW_IMPLICIT)
    }
}
