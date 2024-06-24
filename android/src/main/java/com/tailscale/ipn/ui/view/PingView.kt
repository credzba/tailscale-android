package com.tailscale.ipn.ui.view

// TODO(angott): must mention usage of com.patrykandpatrick.vico library in LICENSES
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineSpec
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.of
import com.patrykandpatrick.vico.compose.common.shader.color
import com.patrykandpatrick.vico.compose.common.shader.verticalGradient
import com.patrykandpatrick.vico.compose.common.shape.dashed
import com.patrykandpatrick.vico.core.cartesian.axis.AxisItemPlacer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.core.common.Dimensions
import com.patrykandpatrick.vico.core.common.shader.DynamicShader
import com.patrykandpatrick.vico.core.common.shape.Shape
import com.tailscale.ipn.R
import com.tailscale.ipn.ui.model.Tailcfg
import com.tailscale.ipn.ui.theme.ts_color_light_blue
import com.tailscale.ipn.ui.util.ConnectionMode
import com.tailscale.ipn.ui.viewModel.PingViewModel
import java.text.DecimalFormat

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PingView(model: PingViewModel = viewModel()) {
  val connectionMode: ConnectionMode by
      model.connectionMode.collectAsState(initial = ConnectionMode.NotConnected())
  val peer: Tailcfg.Node? by model.peer.collectAsState()
  val lastLatencyValue: String by model.lastLatencyValue.collectAsState()
  val pingValues: List<Double> by model.latencyValues.collectAsState()
  val errorMessage: String? by model.errorMessage.collectAsState()

  Column(
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 36.dp)) {
        Row {
          Column {
            Text(
                stringResource(R.string.pinging_node_name, peer?.ComputedName ?: "???"),
                fontStyle = MaterialTheme.typography.titleLarge.fontStyle,
                fontWeight = FontWeight.Bold)
            if (pingValues.isNotEmpty()) {
              AnimatedContent(targetState = connectionMode, contentKey = { it.contentKey() }) {
                  targetConnectionMode ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(
                      painter = painterResource(id = targetConnectionMode.iconDrawable()),
                      contentDescription = null,
                      tint = targetConnectionMode.color())
                  Text(
                      targetConnectionMode.titleString(),
                      fontSize = MaterialTheme.typography.bodySmall.fontSize,
                      color = targetConnectionMode.color())
                }
              }
            }
          }

          AnimatedContent(
              targetState = lastLatencyValue,
              transitionSpec = {
                // Transition copied from
                // https://developer.android.com/develop/ui/compose/animation/composables-modifiers#animatedcontent
                // with some modernizations applied.

                // Compare the incoming number with the previous number.
                if (targetState > initialState) {
                      // If the target number is larger, it slides up and fades in
                      // while the initial (smaller) number slides up and fades out.
                      (slideInVertically { height -> height } + fadeIn()).togetherWith(
                          slideOutVertically { height -> -height } + fadeOut())
                    } else {
                      // If the target number is smaller, it slides down and fades in
                      // while the initial number slides down and fades out.
                      (slideInVertically { height -> -height } + fadeIn()).togetherWith(
                          slideOutVertically { height -> height } + fadeOut())
                    }
                    .using(
                        // Disable clipping since the faded slide-in/out should
                        // be displayed out of bounds.
                        SizeTransform(clip = false))
              }) { latency ->
                Text(
                    latency,
                    fontFamily = FontFamily.Monospace,
                    fontSize = MaterialTheme.typography.titleLarge.fontSize,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth())
              }
        }

        if (pingValues.isNotEmpty()) {
          CartesianChartHost(
              modifier = Modifier.padding(top = 2.dp),
              chart =
                  rememberCartesianChart(
                      rememberLineCartesianLayer(
                          listOf(
                              rememberLineSpec(
                                  shader = DynamicShader.color(ts_color_light_blue),
                                  thickness = 3.dp,
                                  backgroundShader =
                                      DynamicShader.verticalGradient(
                                          arrayOf(
                                              ts_color_light_blue.copy(alpha = 0.4f),
                                              ts_color_light_blue.copy(alpha = 0f))),
                              ),
                          )),
                      startAxis =
                          rememberStartAxis(
                              valueFormatter =
                                  CartesianValueFormatter.decimal(
                                      decimalFormat = DecimalFormat("#;−#")),
                              itemPlacer =
                                  remember { AxisItemPlacer.Vertical.count(count = { 4 }) },
                              guideline =
                                  rememberLineComponent(
                                      color = MaterialTheme.colorScheme.outlineVariant,
                                      shape =
                                          remember {
                                            Shape.dashed(
                                                dashLength = 18.dp,
                                                gapLength = 24.dp,
                                                shape = Shape.Rectangle,
                                            )
                                          }),
                              label =
                                  rememberAxisLabelComponent(
                                      color = MaterialTheme.colorScheme.onBackground,
                                      padding = Dimensions.of(horizontal = 6.dp)))),
              model = CartesianChartModel(LineCartesianLayerModel.build { series(pingValues) }),
          )
        } else {
          errorMessage?.also { error ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(6.dp, alignment = Alignment.CenterVertically),
                modifier = Modifier.fillMaxWidth().height(200.dp)) {
                  Icon(
                      painter = painterResource(id = R.drawable.warning),
                      modifier = Modifier.size(48.dp),
                      contentDescription = null,
                      tint = Color.Red)
                  Text(
                      stringResource(id = R.string.pingFailed),
                      fontSize = MaterialTheme.typography.titleMedium.fontSize,
                      fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                      color = Color.Red)
                  Text(
                      error,
                      textAlign = TextAlign.Center,
                      color = Color.Red,
                  )
                }
          }
              ?: run {
                Column(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                      TailscaleLogoView(
                          true, usesOnBackgroundColors = false, Modifier.size(36.dp).alpha(0.4f))
                    }
              }
        }
      }
}

fun Double.roundedString(decimals: Int): String = "%.${decimals}f".format(this)
