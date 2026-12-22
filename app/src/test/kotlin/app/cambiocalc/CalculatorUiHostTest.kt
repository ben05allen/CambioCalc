package app.cambiocalc

import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalculatorUiHostTest : CalculatorUiChecks()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "de-rDE-w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GermanLargeTextUiHostTest : CalculatorUiChecks() {
    @Before
    override fun setUp() {
        RuntimeEnvironment.setFontScale(1.5f)
        super.setUp()
    }

    @After
    override fun tearDown() {
        try {
            super.tearDown()
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w800dp-h1280dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletUiHostTest : CalculatorUiChecks()
