# libsuplaclient.so resolves Java/Kotlin classes and members by their JVM names.
# Keep its JNI entry points, callbacks, and protocol objects, including inherited
# members, when updating the native library or these classes.

-keep class org.supla.android.data.source.local.calendar.DayOfWeek { *; }
-keep class org.supla.android.data.source.local.calendar.QuarterOfHour { *; }

-keep class org.supla.android.data.source.remote.AutomaticTimeSyncField { *; }
-keep class org.supla.android.data.source.remote.ButtonVolumeField { *; }
-keep class org.supla.android.data.source.remote.ChannelConfigType { *; }
-keep class org.supla.android.data.source.remote.ConfigResult { *; }
-keep class org.supla.android.data.source.remote.DisableUserInterfaceField { *; }
-keep class org.supla.android.data.source.remote.Field { *; }
-keep class org.supla.android.data.source.remote.FieldType { *; }
-keep class org.supla.android.data.source.remote.HomeScreenContent { *; }
-keep class org.supla.android.data.source.remote.HomeScreenContentField { *; }
-keep class org.supla.android.data.source.remote.HomeScreenOffDelayField { *; }
-keep class org.supla.android.data.source.remote.ScreenBrightnessField { *; }
-keep class org.supla.android.data.source.remote.StatusLedField { *; }
-keep class org.supla.android.data.source.remote.StatusLedType { *; }
-keep class org.supla.android.data.source.remote.SuplaChannelConfig { *; }
-keep class org.supla.android.data.source.remote.SuplaDeviceConfig { *; }
-keep class org.supla.android.data.source.remote.UIDisabled { *; }

-keep class org.supla.android.data.source.remote.actiontrigger.SuplaChannelActionTriggerConfig { *; }

-keep class org.supla.android.data.source.remote.channel.SuplaChannelAvailabilityStatus { *; }

-keep class org.supla.android.data.source.remote.container.SuplaChannelContainerConfig { *; }
-keep class org.supla.android.data.source.remote.container.SuplaSensorInfo { *; }

-keep class org.supla.android.data.source.remote.gpm.SuplaChannelConfigMeasurementChartType { *; }
-keep class org.supla.android.data.source.remote.gpm.SuplaChannelConfigMeterChartType { *; }
-keep class org.supla.android.data.source.remote.gpm.SuplaChannelConfigMeterCounterType { *; }
-keep class org.supla.android.data.source.remote.gpm.SuplaChannelGeneralPurposeMeasurementConfig { *; }
-keep class org.supla.android.data.source.remote.gpm.SuplaChannelGeneralPurposeMeterConfig { *; }

-keep class org.supla.android.data.source.remote.hvac.SuplaButtonMode { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaChannelHvacConfig { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaChannelWeeklyScheduleConfig { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaHvacAlgorithm { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaHvacMode { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaHvacTemperatures { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaHvacThermometerType { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaRelayMode { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaScheduleProgram { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaTemperatureControlType { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaWeeklyScheduleEntry { *; }
-keep class org.supla.android.data.source.remote.hvac.SuplaWeeklyScheduleProgram { *; }
-keep class org.supla.android.data.source.remote.hvac.ThermostatSubfunction { *; }

-keep class org.supla.android.data.source.remote.rollershutter.SuplaChannelFacadeBlindConfig { *; }
-keep class org.supla.android.data.source.remote.rollershutter.SuplaChannelRollerShutterConfig { *; }
-keep class org.supla.android.data.source.remote.rollershutter.SuplaTiltControlType { *; }

-keep class org.supla.android.lib.SuplaCfg { *; }
-keep class org.supla.android.lib.SuplaChannel { *; }
-keep class org.supla.android.lib.SuplaChannelBase { *; }
-keep class org.supla.android.lib.SuplaChannelBasicCfg { *; }
-keep class org.supla.android.lib.SuplaChannelElectricityMeterValue { *; }
-keep class org.supla.android.lib.SuplaChannelElectricityMeterValue$Measurement { *; }
-keep class org.supla.android.lib.SuplaChannelElectricityMeterValue$Summary { *; }
-keep class org.supla.android.lib.SuplaChannelExtendedValue { *; }
-keep class org.supla.android.lib.SuplaChannelExtendedValueUpdate { *; }
-keep class org.supla.android.lib.SuplaChannelGroup { *; }
-keep class org.supla.android.lib.SuplaChannelGroupRelation { *; }
-keep class org.supla.android.lib.SuplaChannelImpulseCounterValue { *; }
-keep class org.supla.android.lib.SuplaChannelRelation { *; }
-keep class org.supla.android.lib.SuplaChannelState { *; }
-keep class org.supla.android.lib.SuplaChannelThermostatValue { *; }
-keep class org.supla.android.lib.SuplaChannelValue { *; }
-keep class org.supla.android.lib.SuplaChannelValueUpdate { *; }
-keep class org.supla.android.lib.SuplaClient { *; }
-keep class org.supla.android.lib.SuplaConnError { *; }
-keep class org.supla.android.lib.SuplaEvent { *; }
-keep class org.supla.android.lib.SuplaLocation { *; }
-keep class org.supla.android.lib.SuplaMinVersionRequired { *; }
-keep class org.supla.android.lib.SuplaOAuthToken { *; }
-keep class org.supla.android.lib.SuplaRegisterError { *; }
-keep class org.supla.android.lib.SuplaRegisterResult { *; }
-keep class org.supla.android.lib.SuplaRegistrationEnabled { *; }
-keep class org.supla.android.lib.SuplaScene { *; }
-keep class org.supla.android.lib.SuplaSceneState { *; }
-keep class org.supla.android.lib.SuplaThermostatScheduleCfg { *; }
-keep class org.supla.android.lib.SuplaTimerState { *; }
-keep class org.supla.android.lib.SuplaVersionError { *; }
-keep class org.supla.android.lib.ZWaveNode { *; }
-keep class org.supla.android.lib.ZWaveWakeUpSettings { *; }

-keep class org.supla.android.lib.actions.ActionId { *; }
-keep class org.supla.android.lib.actions.ActionParameters { *; }
-keep class org.supla.android.lib.actions.AtActionParameters { *; }
-keep class org.supla.android.lib.actions.HvacActionParameters { *; }
-keep class org.supla.android.lib.actions.RelayActionParameters { *; }
-keep class org.supla.android.lib.actions.RgbwActionParameters { *; }
-keep class org.supla.android.lib.actions.ShadingSystemActionParameters { *; }
-keep class org.supla.android.lib.actions.SubjectType { *; }

-keep class org.supla.android.lib.dto.AuthDataDto { *; }

-keep class org.supla.android.lib.singlecall.ChannelValue { *; }
-keep class org.supla.android.lib.singlecall.ContainerLevel { *; }
-keep class org.supla.android.lib.singlecall.DoubleValue { *; }
-keep class org.supla.android.lib.singlecall.ElectricityMeterValue { *; }
-keep class org.supla.android.lib.singlecall.ResultException { *; }
-keep class org.supla.android.lib.singlecall.RollerShutterPosition { *; }
-keep class org.supla.android.lib.singlecall.SingleCall { *; }
-keep class org.supla.android.lib.singlecall.StateOfOpening { *; }
-keep class org.supla.android.lib.singlecall.TemperatureAndHumidity { *; }

# Gson uses JVM field names for the shared DTOs returned by the Cloud API.
-keep class org.supla.core.shared.data.model.rest.ImpulseCounterPhotoDto { *; }
-keep class org.supla.core.shared.data.model.rest.UserIconDto { *; }
-keep class org.supla.core.shared.data.model.rest.channel.DefaultChannelDto { *; }
-keep class org.supla.core.shared.data.model.rest.channel.ElectricityChannelDto { *; }
-keep class org.supla.core.shared.data.model.rest.channel.ElectricityMeterConfigDto { *; }
