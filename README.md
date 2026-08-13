# AndroidCompass

一个原生 Android 指南针示例应用，使用加速度计和磁力计计算手机当前方位角，并用自定义 View 绘制罗盘。

## 功能

- 实时显示 0°-359° 方位角和中文方向名称。
- 使用低通滤波降低传感器抖动。
- 缺少传感器或磁场读数不稳定时显示提示。
- 无第三方运行时依赖，界面完全由 Java 代码绘制。

## 构建

```bash
./gradlew assembleDebug
```

如果本地没有 Gradle Wrapper，可使用已安装的 Gradle：

```bash
gradle assembleDebug
```
