package com.galaga.fixes;

import android.os.PersistableBundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;

import de.robv.android.xposed.IXposedHookInitPackageResources;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_InitPackageResources;
import de.robv.android.xposed.callbacks.XC_LayoutInflated;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage, IXposedHookInitPackageResources {

    private static final int[] LTE_RSRP = {-126, -118, -110, -97};
    private static final int[] WCDMA_RSCP = {-112, -107, -97, -91};
    private static final int[] NR_SSRSRP = {-119, -113, -105, -97};

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.android.phone".equals(lpparam.packageName) &&
            !"com.android.systemui".equals(lpparam.packageName)) {
            return;
        }

        try {
            Class<?> ccm = XposedHelpers.findClass("android.telephony.CarrierConfigManager", lpparam.classLoader);
            XposedBridge.hookAllMethods(ccm, "getConfigForSubId", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.getResult() instanceof PersistableBundle) {
                        PersistableBundle bundle = (PersistableBundle) param.getResult();
                        bundle.putIntArray("lte_rsrp_thresholds_int_array", LTE_RSRP);
                        bundle.putIntArray("wcdma_rscp_thresholds_int_array", WCDMA_RSCP);
                        bundle.putIntArray("5g_nr_ssrsrp_thresholds_int_array", NR_SSRSRP);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("GalagaFixes: CarrierConfig hook failed: " + t);
        }
    }

    @Override
    public void handleInitPackageResources(XC_InitPackageResources.InitPackageResourcesParam resparam) {
        if (!"com.android.systemui".equals(resparam.packageName)) return;

        String[] layouts = {
            "biometric_prompt_one_pane_layout",
            "biometric_prompt_two_pane_layout"
        };

        for (String layout : layouts) {
            try {
                resparam.res.hookLayout("com.android.systemui", "layout", layout, new XC_LayoutInflated() {
                    @Override
                    public void handleLayoutInflated(LayoutInflatedParam liparam) {
                        int id = liparam.res.getIdentifier("indicator", "id", "com.android.systemui");
                        if (id == 0) return;

                        View indicator = liparam.view.findViewById(id);
                        if (indicator == null) return;

                        ViewGroup.LayoutParams lp = indicator.getLayoutParams();
                        if (lp != null) {
                            try {
                                XposedHelpers.setIntField(lp, "bottomToTop", -1);
                                XposedHelpers.setIntField(lp, "bottomToBottom", 0); // PARENT_ID
                                XposedHelpers.setFloatField(lp, "verticalBias", 0.5f);

                                if (lp instanceof ViewGroup.MarginLayoutParams) {
                                    int margin36dp = (int) TypedValue.applyDimension(
                                        TypedValue.COMPLEX_UNIT_DIP, 36f,
                                        liparam.res.getDisplayMetrics()
                                    );
                                    ((ViewGroup.MarginLayoutParams) lp).bottomMargin = margin36dp;
                                }
                                indicator.setLayoutParams(lp);
                            } catch (Throwable t) {
                                XposedBridge.log("GalagaFixes: LayoutParams patch failed: " + t);
                            }
                        }
                    }
                });
            } catch (Throwable t) {
                XposedBridge.log("GalagaFixes: Failed to hook " + layout + ": " + t);
            }
        }
    }
                                                   }
