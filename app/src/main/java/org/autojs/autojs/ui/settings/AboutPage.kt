package org.autojs.autojs.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aiselp.autox.ui.material3.components.BackTopAppBar
import org.autojs.autojs.Pref
import org.autojs.autoxjs.R

private data class FeatureItemData(
    val iconRes: Int,
    val title: String,
    val description: String,
)

private data class DeveloperData(
    val name: String,
    val role: String,
    val githubUrl: String,
)

@Composable
fun AboutScreen(
    versionName: String,
    onLogoClick: () -> Unit,
    onDocsClick: () -> Unit,
    onGitHubClick: () -> Unit,
    onReleasesClick: () -> Unit,
    onQQClick: () -> Unit,
    onEmailClick: () -> Unit,
    onDeveloperClick: () -> Unit,
    onDeveloperUrlClick: (String) -> Unit,
    onLicensesClick: () -> Unit,
    onShareClick: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            BackTopAppBar(
                title = stringResource(R.string.text_about),
                onBack = onBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onShareClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_share_white_48dp),
                    contentDescription = stringResource(R.string.share_app),
                    tint = MaterialTheme.colorScheme.onSecondary,
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            AboutHeaderCard(
                versionName = versionName,
                onLogoClick = onLogoClick,
            )

            AboutFeaturesCard()

            AboutDevelopersCard(
                onDeveloperUrlClick = onDeveloperUrlClick,
            )

            AboutLinksCard(
                onDocsClick = onDocsClick,
                onGitHubClick = onGitHubClick,
                onReleasesClick = onReleasesClick,
                onQQClick = onQQClick,
                onEmailClick = onEmailClick,
                onDeveloperClick = onDeveloperClick,
                onLicensesClick = onLicensesClick,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.copyright),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutHeaderCard(
    versionName: String,
    onLogoClick: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(96.dp)
                    .clickable(onClick = onLogoClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.autojs_logo1),
                        contentDescription = stringResource(R.string.text_about),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "AutoX.js",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "基于 JavaScript 的 Android 自动化与无障碍服务平台",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = { },
                    label = { Text("v$versionName") }
                )
                AssistChip(
                    onClick = { },
                    label = { Text("Rhino & Node.js") }
                )
                AssistChip(
                    onClick = { },
                    label = { Text("Open Source") }
                )
            }
        }
    }
}

@Composable
private fun AboutFeaturesCard() {
    val features = remember {
        listOf(
            FeatureItemData(
                iconRes = R.drawable.ic_node_js_black,
                title = "JavaScript & Node.js 引擎",
                description = "支持 ES6+ 语法、异步 Promise、定时器及 Node.js 模块扩展"
            ),
            FeatureItemData(
                iconRes = R.drawable.ic_robot_64,
                title = "无障碍自动化服务",
                description = "免 Root 实现界面控件分析、控件选择器查找与智能触摸点击"
            ),
            FeatureItemData(
                iconRes = R.drawable.ic_coordinate,
                title = "图像识别 & PaddleOCR",
                description = "集成快速图色匹配、特征点定位及本地神经网络 OCR 识别"
            ),
            FeatureItemData(
                iconRes = R.drawable.ic_project2,
                title = "独立 APK 打包",
                description = "可将 JS 自动化脚本直接构建并打包为独立的 Android 安装包"
            ),
            FeatureItemData(
                iconRes = R.drawable.ic_layout_hierarchy,
                title = "布局检查器",
                description = "实时抓取与分析屏幕 UI 节点树，快速生成控件选择器"
            )
        )
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "核心特性",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            features.forEachIndexed { index, (iconRes, title, description) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < features.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutDevelopersCard(
    onDeveloperUrlClick: (String) -> Unit,
) {
    val developers = remember {
        listOf(
            DeveloperData("aiselp", "主要维护者", "https://github.com/aiselp"),
            DeveloperData("Playmaker", "核心贡献者", "https://github.com/xcl199f"),
            DeveloperData("vtrayy", "核心贡献者", "https://github.com/vtrayy"),
            DeveloperData("colman-lee", "核心贡献者", "https://github.com/colman-lee"),
            DeveloperData("柱子", "开源贡献者", "https://github.com/wenmin92"),
            DeveloperData("kkevsekk1", "AutoX 创作者", "https://github.com/kkevsekk1"),
            DeveloperData("hyb1996", "Auto.js 创始人", "https://github.com/hyb1996")
        )
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = "开发者与贡献者",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            developers.forEachIndexed { index, (name, role, githubUrl) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDeveloperUrlClick(githubUrl) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = role,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_external_link),
                        contentDescription = name,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (index < developers.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutLinksCard(
    onDocsClick: () -> Unit,
    onGitHubClick: () -> Unit,
    onReleasesClick: () -> Unit,
    onQQClick: () -> Unit,
    onEmailClick: () -> Unit,
    onDeveloperClick: () -> Unit,
    onLicensesClick: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = "项目与社区",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            AboutLinkItem(
                iconRes = R.drawable.ic_web,
                title = stringResource(R.string.text_view_docs),
                subtitle = Pref.getDocumentationUrl(),
                onClick = onDocsClick
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            AboutLinkItem(
                iconRes = R.drawable.ic_github,
                title = stringResource(R.string.github),
                subtitle = stringResource(R.string.my_github),
                onClick = onGitHubClick
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            AboutLinkItem(
                iconRes = R.drawable.ic_check_for_updates,
                title = "版本更新与发布",
                subtitle = "查看最新 Release 动向与更新日志",
                onClick = onReleasesClick
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            AboutLinkItem(
                iconRes = R.drawable.ic_qq_black,
                title = stringResource(R.string.text_qq),
                subtitle = "点击复制群号并打开 QQ 交流",
                onClick = onQQClick
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            AboutLinkItem(
                iconRes = R.drawable.ic_email_black_48dp,
                title = stringResource(R.string.email),
                subtitle = "发送邮件联系开发者团队",
                onClick = onEmailClick
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            AboutLinkItem(
                iconRes = R.drawable.ic_favorites,
                title = "开源许可协议",
                subtitle = "查看本项目依赖的开源第三方软件与许可说明",
                onClick = onLicensesClick
            )
        }
    }
}

@Composable
private fun AboutLinkItem(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_external_link),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(16.dp)
        )
    }
}
