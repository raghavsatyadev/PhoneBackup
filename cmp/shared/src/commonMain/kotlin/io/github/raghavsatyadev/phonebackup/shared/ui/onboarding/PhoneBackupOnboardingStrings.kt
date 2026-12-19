package io.github.raghavsatyadev.phonebackup.shared.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_computer
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_folder
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_history
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_photo_library
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_smartphone
import io.github.raghavsatyadev.phonebackup.shared.resources.action_retry
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_done_msg
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_done_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_task_library
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_task_library_empty
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_task_library_ok
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_task_ping
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_task_ping_ok
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_check_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_cta_open
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_cta_start
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_eyebrow_check
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_eyebrow_connect
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_eyebrow_permissions
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_eyebrow_ready
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_eyebrow_setup
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_eyebrow_storage
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_connect_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_connect_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_feat_backup_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_feat_backup_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_feat_library_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_feat_library_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_feat_receive_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_feat_receive_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_features_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_features_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_folder_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_ready_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_pc_ready_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_allowed
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_btn
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_denied
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_reason1_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_reason1_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_reason2_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_reason2_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_lan_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_not_now
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_btn
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_denied
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_reason1_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_reason1_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_reason2_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_reason2_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_notif_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_perm_settings_btn
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_feat_backup_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_feat_backup_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_feat_library_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_feat_library_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_feat_restore_desc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_feat_restore_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_features_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_features_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_pair_title
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_ready_subtitle_unpaired
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_ready_title_paired
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_phone_ready_title_unpaired
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_ready_subtitle
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_address
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_address_none
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_check
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_check_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_check_none
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_check_ok
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_check_running
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_folder
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_folder_free
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_folder_none
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_how
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_how_value
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_lan
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_not_paired
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_notifications
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_off
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_pc
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_phone
import io.github.raghavsatyadev.phonebackup.shared.resources.onb_summary_phone_none
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Immutable
internal data class OnboardingStrings(
  val eyebrowSetup: String,
  val eyebrowConnect: String,
  val eyebrowPermissions: String,
  val eyebrowCheck: String,
  val eyebrowStorage: String,
  val eyebrowReady: String,
  val phoneFeaturesTitle: String,
  val phoneFeaturesSubtitle: String,
  val phoneFeatBackupTitle: String,
  val phoneFeatBackupDesc: String,
  val phoneFeatLibraryTitle: String,
  val phoneFeatLibraryDesc: String,
  val phoneFeatRestoreTitle: String,
  val phoneFeatRestoreDesc: String,
  val phonePairTitle: String,
  val phonePairSubtitle: String,
  val permLanTitle: String,
  val permLanSubtitle: String,
  val permLanBtn: String,
  val permLanReason1Title: String,
  val permLanReason1Desc: String,
  val permLanReason2Title: String,
  val permLanReason2Desc: String,
  val permLanDenied: String,
  val permNotifTitle: String,
  val permNotifSubtitle: String,
  val permNotifBtn: String,
  val permNotifReason1Title: String,
  val permNotifReason1Desc: String,
  val permNotifReason2Title: String,
  val permNotifReason2Desc: String,
  val permNotifDenied: String,
  val permSettingsBtn: String,
  val permNotNow: String,
  val permAllowed: String,
  val checkTitle: String,
  val checkSubtitle: String,
  val checkTaskPing: String,
  val checkTaskPingOk: String,
  val checkTaskLibrary: String,
  val checkTaskLibraryOk: String,
  val checkTaskLibraryEmpty: String,
  val checkDoneTitle: String,
  val checkDoneMsg: String,
  val retry: String,
  val pcFeaturesTitle: String,
  val pcFeaturesSubtitle: String,
  val pcFeatReceiveTitle: String,
  val pcFeatReceiveDesc: String,
  val pcFeatBackupTitle: String,
  val pcFeatBackupDesc: String,
  val pcFeatLibraryTitle: String,
  val pcFeatLibraryDesc: String,
  val pcFolderTitle: String,
  val pcFolderSubtitle: String,
  val pcConnectTitle: String,
  val pcConnectSubtitle: String,
  val phoneReadyPaired: String,
  val phoneReadyUnpaired: String,
  val pcReadyTitle: String,
  val readySubtitle: String,
  val pcReadySubtitle: String,
  val ctaStart: String,
  val ctaOpen: String,
  val phoneReadyUnpairedSubtitle: String,
  val sumPc: String,
  val sumNotPaired: String,
  val sumCheck: String,
  val sumCheckOk: String,
  val sumCheckRunning: String,
  val sumCheckFailed: String,
  val sumCheckNone: String,
  val sumNotif: String,
  val sumLan: String,
  val sumOff: String,
  val sumHow: String,
  val sumHowValue: String,
  val sumFolder: String,
  val sumFolderNone: String,
  val sumFolderFree: (String, String) -> String,
  val sumAddress: String,
  val sumAddressNone: String,
  val sumPhone: String,
  val sumPhoneNone: String,
)

/** Icons for the first page, so each feature is recognisable at a glance. */
internal class OnboardingFeatureIcons(
  val phone: ImageVector,
  val pc: ImageVector,
  val folder: ImageVector,
  val library: ImageVector,
  val restore: ImageVector,
)

@Composable
internal fun rememberFeatureIcons(): OnboardingFeatureIcons =
  OnboardingFeatureIcons(
    phone = vectorResource(Res.drawable.ic_smartphone),
    pc = vectorResource(Res.drawable.ic_computer),
    folder = vectorResource(Res.drawable.ic_folder),
    library = vectorResource(Res.drawable.ic_photo_library),
    restore = vectorResource(Res.drawable.ic_history),
  )

@Composable
internal fun rememberOnboardingStrings(pcLabel: String, photoCount: Int?, pcAddress: String): OnboardingStrings {
  val freeTemplate = stringResource(Res.string.onb_summary_folder_free, "__PATH__", "__FREE__")
  return OnboardingStrings(
    eyebrowSetup = stringResource(Res.string.onb_eyebrow_setup),
    eyebrowConnect = stringResource(Res.string.onb_eyebrow_connect),
    eyebrowPermissions = stringResource(Res.string.onb_eyebrow_permissions),
    eyebrowCheck = stringResource(Res.string.onb_eyebrow_check),
    eyebrowStorage = stringResource(Res.string.onb_eyebrow_storage),
    eyebrowReady = stringResource(Res.string.onb_eyebrow_ready),
    phoneFeaturesTitle = stringResource(Res.string.onb_phone_features_title),
    phoneFeaturesSubtitle = stringResource(Res.string.onb_phone_features_subtitle),
    phoneFeatBackupTitle = stringResource(Res.string.onb_phone_feat_backup_title),
    phoneFeatBackupDesc = stringResource(Res.string.onb_phone_feat_backup_desc),
    phoneFeatLibraryTitle = stringResource(Res.string.onb_phone_feat_library_title),
    phoneFeatLibraryDesc = stringResource(Res.string.onb_phone_feat_library_desc),
    phoneFeatRestoreTitle = stringResource(Res.string.onb_phone_feat_restore_title),
    phoneFeatRestoreDesc = stringResource(Res.string.onb_phone_feat_restore_desc),
    phonePairTitle = stringResource(Res.string.onb_phone_pair_title),
    phonePairSubtitle = stringResource(Res.string.onb_phone_pair_subtitle),
    permLanTitle = stringResource(Res.string.onb_perm_lan_title),
    permLanSubtitle = stringResource(Res.string.onb_perm_lan_subtitle),
    permLanBtn = stringResource(Res.string.onb_perm_lan_btn),
    permLanReason1Title = stringResource(Res.string.onb_perm_lan_reason1_title),
    permLanReason1Desc = stringResource(Res.string.onb_perm_lan_reason1_desc),
    permLanReason2Title = stringResource(Res.string.onb_perm_lan_reason2_title),
    permLanReason2Desc = stringResource(Res.string.onb_perm_lan_reason2_desc),
    permLanDenied = stringResource(Res.string.onb_perm_lan_denied),
    permNotifTitle = stringResource(Res.string.onb_perm_notif_title),
    permNotifSubtitle = stringResource(Res.string.onb_perm_notif_subtitle),
    permNotifBtn = stringResource(Res.string.onb_perm_notif_btn),
    permNotifReason1Title = stringResource(Res.string.onb_perm_notif_reason1_title),
    permNotifReason1Desc = stringResource(Res.string.onb_perm_notif_reason1_desc),
    permNotifReason2Title = stringResource(Res.string.onb_perm_notif_reason2_title),
    permNotifReason2Desc = stringResource(Res.string.onb_perm_notif_reason2_desc),
    permNotifDenied = stringResource(Res.string.onb_perm_notif_denied),
    permSettingsBtn = stringResource(Res.string.onb_perm_settings_btn),
    permNotNow = stringResource(Res.string.onb_perm_not_now),
    permAllowed = stringResource(Res.string.onb_perm_allowed),
    checkTitle = stringResource(Res.string.onb_check_title),
    checkSubtitle = stringResource(Res.string.onb_check_subtitle, pcLabel),
    checkTaskPing = stringResource(Res.string.onb_check_task_ping, pcLabel),
    checkTaskPingOk = stringResource(Res.string.onb_check_task_ping_ok, pcAddress),
    checkTaskLibrary = stringResource(Res.string.onb_check_task_library),
    checkTaskLibraryOk = stringResource(Res.string.onb_check_task_library_ok, (photoCount ?: 0).toString()),
    checkTaskLibraryEmpty = stringResource(Res.string.onb_check_task_library_empty),
    checkDoneTitle = stringResource(Res.string.onb_check_done_title),
    checkDoneMsg = stringResource(Res.string.onb_check_done_msg, pcLabel),
    retry = stringResource(Res.string.action_retry),
    pcFeaturesTitle = stringResource(Res.string.onb_pc_features_title),
    pcFeaturesSubtitle = stringResource(Res.string.onb_pc_features_subtitle),
    pcFeatReceiveTitle = stringResource(Res.string.onb_pc_feat_receive_title),
    pcFeatReceiveDesc = stringResource(Res.string.onb_pc_feat_receive_desc),
    pcFeatBackupTitle = stringResource(Res.string.onb_pc_feat_backup_title),
    pcFeatBackupDesc = stringResource(Res.string.onb_pc_feat_backup_desc),
    pcFeatLibraryTitle = stringResource(Res.string.onb_pc_feat_library_title),
    pcFeatLibraryDesc = stringResource(Res.string.onb_pc_feat_library_desc),
    pcFolderTitle = stringResource(Res.string.onb_pc_folder_title),
    pcFolderSubtitle = stringResource(Res.string.onb_pc_folder_subtitle),
    pcConnectTitle = stringResource(Res.string.onb_pc_connect_title),
    pcConnectSubtitle = stringResource(Res.string.onb_pc_connect_subtitle),
    phoneReadyPaired = stringResource(Res.string.onb_phone_ready_title_paired),
    phoneReadyUnpaired = stringResource(Res.string.onb_phone_ready_title_unpaired),
    pcReadyTitle = stringResource(Res.string.onb_pc_ready_title),
    readySubtitle = stringResource(Res.string.onb_ready_subtitle),
    pcReadySubtitle = stringResource(Res.string.onb_pc_ready_subtitle),
    ctaStart = stringResource(Res.string.onb_cta_start),
    ctaOpen = stringResource(Res.string.onb_cta_open),
    phoneReadyUnpairedSubtitle = stringResource(Res.string.onb_phone_ready_subtitle_unpaired),
    sumPc = stringResource(Res.string.onb_summary_pc),
    sumNotPaired = stringResource(Res.string.onb_summary_not_paired),
    sumCheck = stringResource(Res.string.onb_summary_check),
    sumCheckOk = stringResource(Res.string.onb_summary_check_ok),
    sumCheckRunning = stringResource(Res.string.onb_summary_check_running),
    sumCheckFailed = stringResource(Res.string.onb_summary_check_failed),
    sumCheckNone = stringResource(Res.string.onb_summary_check_none),
    sumNotif = stringResource(Res.string.onb_summary_notifications),
    sumLan = stringResource(Res.string.onb_summary_lan),
    sumOff = stringResource(Res.string.onb_summary_off),
    sumHow = stringResource(Res.string.onb_summary_how),
    sumHowValue = stringResource(Res.string.onb_summary_how_value),
    sumFolder = stringResource(Res.string.onb_summary_folder),
    sumFolderNone = stringResource(Res.string.onb_summary_folder_none),
    sumFolderFree = { path, free -> freeTemplate.replace("__PATH__", path).replace("__FREE__", free) },
    sumAddress = stringResource(Res.string.onb_summary_address),
    sumAddressNone = stringResource(Res.string.onb_summary_address_none),
    sumPhone = stringResource(Res.string.onb_summary_phone),
    sumPhoneNone = stringResource(Res.string.onb_summary_phone_none),
  )
}
