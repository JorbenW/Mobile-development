package edu.ap.savebite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import edu.ap.savebite.R
import edu.ap.savebite.ui.theme.ErrorBackground
import edu.ap.savebite.ui.theme.ErrorText
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Tomato

/** The hard offset shadow from the wireframes, drawn behind the element. */
fun Modifier.hardShadow(offset: Dp = 4.dp, cornerRadius: Dp = 14.dp) = drawBehind {
    drawRoundRect(
        color = Ink,
        topLeft = Offset(offset.toPx(), offset.toPx()),
        size = size,
        cornerRadius = CornerRadius(cornerRadius.toPx())
    )
}

/** Main red button. Shows a spinner instead of the text while [isLoading]. */
@Composable
fun SaveBiteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(2.dp, Ink),
        colors = ButtonDefaults.buttonColors(
            containerColor = Tomato,
            contentColor = Color.White,
            // Keep the brand color while loading, the spinner shows the state
            disabledContainerColor = Tomato,
            disabledContentColor = Color.White
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).hardShadow()
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Secondary white button with a smaller hard shadow, e.g. "Kies uit galerij". Shows a spinner while [isLoading]. */
@Composable
fun SaveBiteSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(2.dp, Ink),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Ink,
            disabledContainerColor = Color.White,
            disabledContentColor = Ink.copy(alpha = 0.4f)
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 42.dp).hardShadow(offset = 3.dp, cornerRadius = 12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = Tomato, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** Text field with the label above the box, as in the wireframes. */
@Composable
fun SaveBiteTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isPassword: Boolean = false,
    /** Shown in red below the field (lab OSM: isError + supportingText). */
    errorMessage: String? = null,
    /** False for a longer text such as a description. */
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    // Only the screen state, so it lives here and not in the ViewModel
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if (isPassword) {
                {
                    // Not focusable, so "Next" on the keyboard skips it and goes to the next field
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Icon(
                            painterResource(if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                            contentDescription = stringResource(
                                if (passwordVisible) R.string.hide_password else R.string.show_password
                            ),
                            tint = Ink
                        )
                    }
                }
            } else {
                null
            },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { message -> { Text(message) } },
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorContainerColor = ErrorBackground,
                focusedBorderColor = Tomato,
                unfocusedBorderColor = Ink,
                errorBorderColor = Tomato,
                errorSupportingTextColor = ErrorText
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Small pill with a status, e.g. "Actief" on a bag. */
@Composable
fun StatusBadge(text: String, background: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Ink,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        modifier = modifier
            .background(background, CircleShape)
            .border(2.dp, Ink, CircleShape)
            .padding(horizontal = 10.dp, vertical = 2.dp)
    )
}

/** Neutral confirmation box below a form. */
@Composable
fun InfoMessage(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Ink,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White, MaterialTheme.shapes.small)
            .border(2.dp, Ink, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

/** Red error box below a form. */
@Composable
fun ErrorMessage(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = ErrorText,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier
            .fillMaxWidth()
            .background(ErrorBackground, MaterialTheme.shapes.small)
            .border(2.dp, Tomato, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}
