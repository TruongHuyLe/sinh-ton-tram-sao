package com.tramsao.android;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class SecondaryScreens {
    private final MainActivity app;

    SecondaryScreens(MainActivity app) {
        this.app = app;
    }

    View buildCredentials(boolean register) {
        Context ctx = app;
        LinearLayout card = UiKit.card(ctx);
        TextView userLabel = UiKit.label(ctx, Lang.t("Tên đăng nhập", "Username"), 14f, Palette.TEXT, true);
        EditText username = UiKit.inputField(ctx, Lang.t("vd: phi_hanh_gia_01", "e.g. astronaut_01"), false);
        TextView passLabel = UiKit.label(ctx, Lang.t("Mật khẩu", "Password"), 14f, Palette.TEXT, true);
        EditText password = UiKit.inputField(ctx, Lang.t("Ít nhất 8 ký tự", "At least 8 characters"), true);
        TextView hint = UiKit.label(ctx,
                Lang.t("Tên đăng nhập 3–24 ký tự (a–z, 0–9, _). Mật khẩu 8–128 ký tự.\nTài khoản lưu an toàn ngay trên máy (SQLite offline) và mở khóa đủ 10 màn.",
                        "Username: 3–24 chars (a–z, 0–9, _). Password: 8–128 chars.\nAccounts are stored locally in offline SQLite and unlock all 10 stages."),
                12.5f, Palette.MUTED, false);
        TextView status = UiKit.label(ctx, "", 13f, Palette.RED, false);

        Button submit = UiKit.button(ctx,
                register ? Lang.t("Tạo tài khoản", "Create Account") : Lang.t("Đăng nhập", "Sign In"),
                true, () -> {
                    String name = username.getText().toString();
                    char[] secret = password.getText().toString().toCharArray();
                    password.setText("");
                    app.authenticate(name, secret, register, status);
                });
        Button toggle = UiKit.button(ctx,
                register ? Lang.t("Đã có tài khoản? Đăng nhập", "Already have an account? Sign In")
                        : Lang.t("Chưa có tài khoản? Đăng ký mới", "Create New Account"),
                false, () -> app.open(register ? MainActivity.Screen.LOGIN : MainActivity.Screen.REGISTER));

        card.addView(userLabel, UiKit.fullWidth(ctx, 4));
        card.addView(username, UiKit.fullWidth(ctx, 12));
        card.addView(passLabel, UiKit.fullWidth(ctx, 4));
        card.addView(password, UiKit.fullWidth(ctx, 10));
        card.addView(hint, UiKit.fullWidth(ctx, 14));
        card.addView(submit, UiKit.fullWidth(ctx, 10));
        card.addView(toggle, UiKit.fullWidth(ctx, 8));
        card.addView(status, UiKit.fullWidth(ctx, 0));
        return wrapScroll(ctx, card);
    }

    View buildProfile() {
        Context ctx = app;
        LocalDatabase.Player player = app.currentPlayer();
        Campaign campaign = app.currentCampaign();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout infoCard = UiKit.card(ctx);
        infoCard.addView(UiKit.label(ctx, player.username, 22f, Palette.TEXT, true), UiKit.fullWidth(ctx, 4));
        infoCard.addView(UiKit.label(ctx, Lang.t(
                "Đã vượt " + campaign.cleared() + "/" + Mission.Scenario.values().length + " màn  ·  "
                        + campaign.coins() + " Coin  ·  " + campaign.achievementCount() + "/"
                        + Achievement.values().length + " Thành tích\nTrang bị: EMP ×" + campaign.empStock()
                        + "  ·  Pin Oxy ×" + campaign.oxygenBoostStock()
                        + "  ·  Trang phục: " + campaign.selected().label(),
                "Cleared " + campaign.cleared() + "/" + Mission.Scenario.values().length + " stages  ·  "
                        + campaign.coins() + " Coins  ·  " + campaign.achievementCount() + "/"
                        + Achievement.values().length + " Achievements\nGear: EMP ×" + campaign.empStock()
                        + "  ·  O2 Cells ×" + campaign.oxygenBoostStock()
                        + "  ·  Suit: " + campaign.selected().label()),
                13.5f, Palette.ACCENT, true), UiKit.fullWidth(ctx, 12));

        LinearLayout btnRow = UiKit.row(ctx);
        btnRow.addView(UiKit.button(ctx, Lang.t("Lịch sử", "History"), true,
                () -> app.open(MainActivity.Screen.HISTORY)), UiKit.weighted(ctx, 1f, 8));
        btnRow.addView(UiKit.button(ctx, Lang.t("Đăng xuất", "Sign Out"), false, app::signOut),
                UiKit.weighted(ctx, 1f, 0));
        infoCard.addView(btnRow, UiKit.fullWidth(ctx, 0));
        root.addView(infoCard, UiKit.fullWidth(ctx, 12));

        LinearLayout passCard = UiKit.card(ctx);
        passCard.addView(UiKit.label(ctx, Lang.t("Đổi mật khẩu tài khoản", "Change Account Password"),
                16f, Palette.TEXT, true), UiKit.fullWidth(ctx, 10));
        EditText curPass = UiKit.inputField(ctx, Lang.t("Mật khẩu hiện tại", "Current Password"), true);
        EditText newPass = UiKit.inputField(ctx, Lang.t("Mật khẩu mới (8–128 ký tự)", "New Password (8–128 chars)"), true);
        EditText confPass = UiKit.inputField(ctx, Lang.t("Xác nhận mật khẩu mới", "Confirm New Password"), true);
        TextView status = UiKit.label(ctx, "", 13f, Palette.MUTED, false);

        Button updateBtn = UiKit.button(ctx, Lang.t("Cập nhật mật khẩu", "Update Password"), false, () -> {
            char[] cur = curPass.getText().toString().toCharArray();
            char[] next = newPass.getText().toString().toCharArray();
            char[] conf = confPass.getText().toString().toCharArray();
            curPass.setText("");
            newPass.setText("");
            confPass.setText("");
            if (!Arrays.equals(next, conf)) {
                Arrays.fill(cur, '\0');
                Arrays.fill(next, '\0');
                Arrays.fill(conf, '\0');
                status.setTextColor(Palette.RED);
                status.setText(Lang.t("Xác nhận mật khẩu mới chưa khớp.",
                        "New password confirmation does not match."));
                return;
            }
            app.changePassword(cur, next, status);
        });

        passCard.addView(curPass, UiKit.fullWidth(ctx, 8));
        passCard.addView(newPass, UiKit.fullWidth(ctx, 8));
        passCard.addView(confPass, UiKit.fullWidth(ctx, 10));
        passCard.addView(updateBtn, UiKit.fullWidth(ctx, 8));
        passCard.addView(status, UiKit.fullWidth(ctx, 0));
        root.addView(passCard, UiKit.fullWidth(ctx, 0));
        return wrapScroll(ctx, root);
    }

    View buildArmory(List<View> animatedViews) {
        Context ctx = app;
        Campaign campaign = app.currentCampaign();
        int normalCount = 0;
        int premiumCount = 0;
        int ownedCount = 0;
        for (Skin skin : Skin.values()) {
            if (skin.tier == Skin.Tier.NORMAL) normalCount++;
            else premiumCount++;
            if (campaign.available(skin)) ownedCount++;
        }

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // Wallet Card
        LinearLayout walletCard = UiKit.card(ctx);
        LinearLayout walletRow = UiKit.row(ctx);
        UiKit.GlyphBadgeView coinIcon = new UiKit.GlyphBadgeView(ctx, '$', Palette.GOLD);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(UiKit.dp(ctx, 42), UiKit.dp(ctx, 42));
        iconLp.setMarginEnd(UiKit.dp(ctx, 12));
        walletRow.addView(coinIcon, iconLp);

        LinearLayout walletText = new LinearLayout(ctx);
        walletText.setOrientation(LinearLayout.VERTICAL);
        walletText.addView(UiKit.label(ctx, Lang.t("Coin hiện có: ", "Coins: ") + campaign.coins(),
                18f, Palette.GOLD, true));
        walletText.addView(UiKit.label(ctx,
                Lang.t("Đã sở hữu: ", "Owned: ") + ownedCount + "/" + Skin.values().length
                        + Lang.t("  ·  Mốc mở: Màn 1, 3, 5, 10", "  ·  Milestones: Stages 1, 3, 5, 10"),
                12.5f, Palette.MUTED, false));
        walletRow.addView(walletText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        walletCard.addView(walletRow);
        root.addView(walletCard, UiKit.fullWidth(ctx, 10));

        // Tactical Gear Shop
        LinearLayout gearCard = UiKit.card(ctx);
        gearCard.addView(UiKit.label(ctx, Lang.t("Trang bị chiến thuật (mang vào màn chơi)",
                "Tactical Gear (deployable in missions)"), 13.5f, Palette.ACCENT, true), UiKit.fullWidth(ctx, 8));

        LinearLayout gearRow = UiKit.row(ctx);
        Button empBtn = UiKit.compactButton(ctx, Lang.t(
                "Xung EMP · " + Campaign.EMP_PRICE + "$ (" + campaign.empStock() + "/" + Campaign.EMP_MAX_STOCK + ")",
                "EMP · " + Campaign.EMP_PRICE + "$ (" + campaign.empStock() + "/" + Campaign.EMP_MAX_STOCK + ")"),
                campaign.canBuyEmp(), () -> {
                    if (campaign.buyEmp()) {
                        app.playSfx(AndroidSfx.Cue.COIN);
                        app.syncProgress();
                        app.open(MainActivity.Screen.ARMORY);
                    }
                });
        empBtn.setEnabled(campaign.canBuyEmp());

        Button boostBtn = UiKit.compactButton(ctx, Lang.t(
                "Pin Oxy +25% · " + Campaign.OXYGEN_BOOST_PRICE + "$ (" + campaign.oxygenBoostStock() + "/"
                        + Campaign.OXYGEN_BOOST_MAX_STOCK + ")",
                "O2 +25% · " + Campaign.OXYGEN_BOOST_PRICE + "$ (" + campaign.oxygenBoostStock() + "/"
                        + Campaign.OXYGEN_BOOST_MAX_STOCK + ")"),
                campaign.canBuyOxygenBoost(), () -> {
                    if (campaign.buyOxygenBoost()) {
                        app.playSfx(AndroidSfx.Cue.COIN);
                        app.syncProgress();
                        app.open(MainActivity.Screen.ARMORY);
                    }
                });
        boostBtn.setEnabled(campaign.canBuyOxygenBoost());

        gearRow.addView(empBtn, UiKit.weighted(ctx, 1f, 8));
        gearRow.addView(boostBtn, UiKit.weighted(ctx, 1f, 0));
        gearCard.addView(gearRow);
        root.addView(gearCard, UiKit.fullWidth(ctx, 10));

        // Tier Filters
        Skin.Tier filter = app.getArmoryFilter();
        LinearLayout filterRow = UiKit.row(ctx);
        filterRow.addView(UiKit.compactButton(ctx, Lang.t("Tất cả", "All") + " (" + Skin.values().length + ")",
                filter == null, () -> {
                    app.setArmoryFilter(null);
                    app.open(MainActivity.Screen.ARMORY);
                }), UiKit.weighted(ctx, 1f, 6));
        filterRow.addView(UiKit.compactButton(ctx, Skin.Tier.NORMAL.label() + " (" + normalCount + ")",
                filter == Skin.Tier.NORMAL, () -> {
                    app.setArmoryFilter(Skin.Tier.NORMAL);
                    app.open(MainActivity.Screen.ARMORY);
                }), UiKit.weighted(ctx, 1f, 6));
        filterRow.addView(UiKit.compactButton(ctx, Skin.Tier.PREMIUM.label() + " (" + premiumCount + ")",
                filter == Skin.Tier.PREMIUM, () -> {
                    app.setArmoryFilter(Skin.Tier.PREMIUM);
                    app.open(MainActivity.Screen.ARMORY);
                }), UiKit.weighted(ctx, 1f, 0));
        root.addView(filterRow, UiKit.fullWidth(ctx, 10));

        // 2 columns on portrait phone, 3 columns on landscape/tablet (like PC)
        int cols = ctx.getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE ? 3 : 2;
        List<Skin> filtered = new ArrayList<>();
        for (Skin skin : Skin.values()) {
            if (filter == null || skin.tier == filter) filtered.add(skin);
        }
        for (int i = 0; i < filtered.size(); i += cols) {
            LinearLayout gridRow = UiKit.row(ctx);
            gridRow.setGravity(Gravity.TOP);
            for (int c = 0; c < cols; c++) {
                int idx = i + c;
                int marginEnd = (c < cols - 1) ? 8 : 0;
                if (idx < filtered.size()) {
                    gridRow.addView(buildSkinCard(filtered.get(idx), animatedViews), UiKit.weighted(ctx, 1f, marginEnd));
                } else {
                    gridRow.addView(new View(ctx), UiKit.weighted(ctx, 1f, marginEnd));
                }
            }
            root.addView(gridRow, UiKit.fullWidth(ctx, 10));
        }

        return wrapScroll(ctx, root);
    }

    private View buildSkinCard(Skin skin, List<View> animatedViews) {
        Context ctx = app;
        Campaign campaign = app.currentCampaign();
        boolean equipped = skin == campaign.selected();
        boolean available = campaign.available(skin);
        boolean canBuy = campaign.canBuy(skin);

        LinearLayout card = skin.tier == Skin.Tier.PREMIUM
                ? UiKit.premiumCard(ctx, skin.accent)
                : UiKit.card(ctx, Palette.PANEL, Palette.LINE);

        UiKit.SkinPortraitView portrait = new UiKit.SkinPortraitView(ctx, skin);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 122));
        pLp.bottomMargin = UiKit.dp(ctx, 6);
        card.addView(portrait, pLp);
        animatedViews.add(portrait);

        card.addView(UiKit.label(ctx, skin.label(), 15.5f, skin.accent, true), UiKit.fullWidth(ctx, 2));
        card.addView(UiKit.label(ctx, skin.tier.label()
                        + (skin.tier == Skin.Tier.PREMIUM ? "  ·  " + skin.effect() : ""),
                11f, skin.tier == Skin.Tier.PREMIUM ? Palette.GOLD : Palette.ACCENT, true), UiKit.fullWidth(ctx, 4));

        String req;
        if (available) {
            req = skin.suit();
        } else if (skin.achievementUnlock) {
            req = Lang.t(skin.price + " Coin / 1 thành tựu Ẩn / 20 thành tựu",
                    skin.price + " Coins / 1 Hidden / 20 Achievements");
        } else if (skin.isShopSkin()) {
            int missing = Math.max(0, skin.price - campaign.coins());
            req = missing == 0
                    ? Lang.t("Đủ coin để mua ngay", "Enough coins to buy now")
                    : Lang.t("Cần thêm " + missing + " coin (Giá: " + skin.price + ")",
                            "Need " + missing + " more coins (Price: " + skin.price + ")");
        } else if (app.currentPlayer() == null && skin.unlockStage > Campaign.GUEST_STAGE_LIMIT) {
            req = Lang.t("Đăng nhập & qua màn " + skin.unlockStage, "Sign in & clear Stage " + skin.unlockStage);
        } else {
            req = Lang.t("Qua màn " + skin.unlockStage + " để mở", "Clear Stage " + skin.unlockStage + " to unlock");
        }
        TextView reqView = UiKit.label(ctx, req, 11.5f, Palette.MUTED, false);
        reqView.setMinLines(2);
        card.addView(reqView, UiKit.fullWidth(ctx, 8));

        Button actionBtn;
        if (equipped) {
            actionBtn = UiKit.compactButton(ctx, Lang.t("Đang mặc", "Equipped"), false, null);
            actionBtn.setEnabled(false);
        } else if (available) {
            actionBtn = UiKit.compactButton(ctx, Lang.t("Trang bị", "Equip"), true, () -> {
                if (campaign.select(skin)) {
                    app.playSfx(AndroidSfx.Cue.PICKUP);
                    app.syncProgress();
                    app.open(MainActivity.Screen.ARMORY);
                }
            });
        } else if (skin.isShopSkin()) {
            actionBtn = UiKit.compactButton(ctx, Lang.t("Mua · " + skin.price + " Coin", "Buy · " + skin.price + " Coins"),
                    canBuy, () -> {
                        if (campaign.buy(skin)) {
                            campaign.select(skin);
                            app.playSfx(AndroidSfx.Cue.UNLOCK);
                            app.syncProgress();
                            app.open(MainActivity.Screen.ARMORY);
                        }
                    });
            actionBtn.setEnabled(canBuy);
        } else {
            actionBtn = UiKit.compactButton(ctx, Lang.t("Đang khóa", "Locked"), false, null);
            actionBtn.setEnabled(false);
        }
        card.addView(actionBtn, UiKit.fullWidth(ctx, 0));
        return card;
    }

    View buildAchievements() {
        Context ctx = app;
        Campaign campaign = app.currentCampaign();
        int unlocked = campaign.achievementCount();
        int total = Achievement.values().length;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout summary = UiKit.card(ctx);
        summary.addView(UiKit.label(ctx, Lang.t("Tiến độ thành tích", "Achievement Progress"),
                17f, Palette.TEXT, true), UiKit.fullWidth(ctx, 4));
        summary.addView(UiKit.label(ctx, unlocked + "/" + total
                + Lang.t(" đã mở  ·  10 Dễ · 20 Khá · 10 Khó · 6 Ẩn",
                        " unlocked  ·  10 Easy · 20 Med · 10 Hard · 6 Hidden"),
                12.5f, Palette.GOLD, true), UiKit.fullWidth(ctx, 8));
        UiKit.MeterBar bar = new UiKit.MeterBar(ctx);
        bar.setState(unlocked, total, unlocked == total ? Palette.GOLD : Palette.ACCENT, unlocked + " / " + total);
        summary.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 22)));
        root.addView(summary, UiKit.fullWidth(ctx, 10));

        // Tier filters (2 rows for comfortable phone taps)
        Achievement.Tier filter = app.getAchievementFilter();
        int[] counts = new int[Achievement.Tier.values().length];
        for (Achievement a : Achievement.values()) counts[a.tier.ordinal()]++;

        LinearLayout fRow1 = UiKit.row(ctx);
        fRow1.addView(UiKit.compactButton(ctx, Lang.t("Tất cả", "All") + " (" + total + ")", filter == null, () -> {
            app.setAchievementFilter(null);
            app.open(MainActivity.Screen.ACHIEVEMENTS);
        }), UiKit.weighted(ctx, 1f, 6));
        fRow1.addView(UiKit.compactButton(ctx, Achievement.Tier.EASY.label() + " (" + counts[0] + ")",
                filter == Achievement.Tier.EASY, () -> {
                    app.setAchievementFilter(Achievement.Tier.EASY);
                    app.open(MainActivity.Screen.ACHIEVEMENTS);
                }), UiKit.weighted(ctx, 1f, 6));
        fRow1.addView(UiKit.compactButton(ctx, Achievement.Tier.MEDIUM.label() + " (" + counts[1] + ")",
                filter == Achievement.Tier.MEDIUM, () -> {
                    app.setAchievementFilter(Achievement.Tier.MEDIUM);
                    app.open(MainActivity.Screen.ACHIEVEMENTS);
                }), UiKit.weighted(ctx, 1f, 0));
        root.addView(fRow1, UiKit.fullWidth(ctx, 6));

        LinearLayout fRow2 = UiKit.row(ctx);
        fRow2.addView(UiKit.compactButton(ctx, Achievement.Tier.HARD.label() + " (" + counts[2] + ")",
                filter == Achievement.Tier.HARD, () -> {
                    app.setAchievementFilter(Achievement.Tier.HARD);
                    app.open(MainActivity.Screen.ACHIEVEMENTS);
                }), UiKit.weighted(ctx, 1f, 6));
        fRow2.addView(UiKit.compactButton(ctx, Achievement.Tier.HIDDEN.label() + " (" + counts[3] + ")",
                filter == Achievement.Tier.HIDDEN, () -> {
                    app.setAchievementFilter(Achievement.Tier.HIDDEN);
                    app.open(MainActivity.Screen.ACHIEVEMENTS);
                }), UiKit.weighted(ctx, 1f, 0));
        root.addView(fRow2, UiKit.fullWidth(ctx, 10));

        for (Achievement ach : Achievement.values()) {
            if (filter != null && ach.tier != filter) continue;
            boolean earned = campaign.unlocked(ach);
            boolean masked = !earned && ach.tier == Achievement.Tier.HIDDEN;

            LinearLayout tile = UiKit.card(ctx, Palette.PANEL, earned ? ach.color : Palette.LINE);
            LinearLayout row = UiKit.row(ctx);
            UiKit.GlyphBadgeView icon = new UiKit.GlyphBadgeView(ctx, masked ? '?' : ach.icon,
                    earned ? ach.color : Palette.MUTED);
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(UiKit.dp(ctx, 42), UiKit.dp(ctx, 42));
            iLp.setMarginEnd(UiKit.dp(ctx, 10));
            row.addView(icon, iLp);

            LinearLayout body = new LinearLayout(ctx);
            body.setOrientation(LinearLayout.VERTICAL);
            LinearLayout top = UiKit.row(ctx);
            String title = masked ? Lang.t("Thành tựu ẩn", "Hidden Achievement") : ach.title();
            top.addView(UiKit.label(ctx, title, 14.5f, earned ? ach.color : Palette.MUTED, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(UiKit.label(ctx,
                    "[" + ach.tier.label() + "] " + (earned ? "✓" : "🔒"),
                    11.5f, earned ? Palette.GOLD : ach.tier.color, true));
            body.addView(top, UiKit.fullWidth(ctx, 3));
            body.addView(UiKit.label(ctx, masked ? ach.hiddenHint() : ach.description(),
                    12.5f, Palette.MUTED, false));
            row.addView(body, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tile.addView(row);
            root.addView(tile, UiKit.fullWidth(ctx, 8));
        }

        return wrapScroll(ctx, root);
    }

    View buildStationLogs() {
        Context ctx = app;
        Campaign campaign = app.currentCampaign();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        root.addView(UiKit.label(ctx,
                Lang.t("Đã giải mã ", "Decrypted ") + campaign.unlockedLogCount() + "/"
                        + StationLog.values().length + Lang.t(" bản ghi trạm.", " station logs."),
                13.5f, Palette.GOLD, true), UiKit.fullWidth(ctx, 10));

        final LinearLayout detailCard = UiKit.card(ctx, Palette.PANEL_ALT, Palette.ACCENT);
        TextView meta = UiKit.label(ctx, "", 12f, Palette.ACCENT, true);
        TextView title = UiKit.label(ctx, "", 18f, Palette.TEXT, true);
        TextView author = UiKit.label(ctx, "", 12.5f, Palette.MUTED, false);
        TextView body = UiKit.label(ctx, "", 13.5f, Palette.TEXT, false);
        body.setLineSpacing(0f, 1.25f);
        LinearLayout tipBox = UiKit.card(ctx, Palette.BG, Palette.LINE);
        TextView tipTitle = UiKit.label(ctx, Lang.t("Ghi chú chiến thuật", "Tactical Note"), 12f, Palette.GOLD, true);
        TextView tipText = UiKit.label(ctx, "", 12.5f, Palette.MUTED, false);
        tipBox.addView(tipTitle, UiKit.fullWidth(ctx, 3));
        tipBox.addView(tipText);

        detailCard.addView(meta, UiKit.fullWidth(ctx, 4));
        detailCard.addView(title, UiKit.fullWidth(ctx, 2));
        detailCard.addView(author, UiKit.fullWidth(ctx, 10));
        detailCard.addView(body, UiKit.fullWidth(ctx, 10));
        detailCard.addView(tipBox, UiKit.fullWidth(ctx, 0));
        root.addView(detailCard, UiKit.fullWidth(ctx, 12));

        Runnable[] selectEntry = new Runnable[StationLog.values().length];
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < StationLog.values().length; i++) {
            final int idx = i;
            StationLog entry = StationLog.values()[i];
            boolean unlocked = entry.unlocked(campaign);
            String caption = entry.code + "  ·  " + entry.title() + "   ["
                    + (unlocked ? Lang.t("Đã mở", "Open") : Lang.t("Khóa", "Locked")) + "]";
            Button btn = UiKit.compactButton(ctx, caption, false, () -> selectEntry[idx].run());
            btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            btn.setTextColor(unlocked ? Palette.TEXT : Palette.MUTED);
            buttons.add(btn);
            selectEntry[i] = () -> {
                meta.setText(entry.code + "  ·  " + entry.sector() + "  ·  "
                        + (unlocked ? Lang.t("ĐÃ GIẢI MÃ", "DECRYPTED") : Lang.t("ĐANG KHÓA", "ENCRYPTED")));
                meta.setTextColor(unlocked ? Palette.ACCENT : Palette.RED);
                title.setText(entry.title());
                author.setText(unlocked
                        ? Lang.t("Nguồn: ", "Source: ") + entry.author()
                        : Lang.t("Quyền truy cập: Đang khóa", "Access: Locked"));
                body.setTextColor(unlocked ? Palette.TEXT : Palette.MUTED);
                body.setText(unlocked ? entry.body()
                        : Lang.t("Bản ghi đang được mã hóa.\n\n", "This log is encrypted.\n\n")
                                + entry.unlockRequirement());
                tipText.setText(unlocked ? entry.tip()
                        : Lang.t("Giải mã bản ghi để xem ghi chú chiến thuật.",
                                "Decrypt this log to reveal tactical notes."));
                for (int b = 0; b < buttons.size(); b++) {
                    buttons.get(b).setBackground(UiKit.buttonBackground(ctx, b == idx, 0));
                    buttons.get(b).setTextColor(b == idx ? Palette.BG
                            : (StationLog.values()[b].unlocked(campaign) ? Palette.TEXT : Palette.MUTED));
                }
            };
            root.addView(btn, UiKit.fullWidth(ctx, 6));
        }
        selectEntry[0].run();
        return wrapScroll(ctx, root);
    }

    View buildMapPage() {
        Context ctx = app;
        Mission mission = app.currentMission();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        StationMapView mapView = new StationMapView(ctx);
        mapView.setMission(mission, app.isCoordinates(), false);
        LinearLayout.LayoutParams mapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        mapLp.bottomMargin = UiKit.dp(ctx, 10);
        root.addView(mapView, mapLp);

        LinearLayout legend = UiKit.card(ctx);
        StringBuilder sb = new StringBuilder();
        sb.append(Lang.t(
                "S Xuất phát · D Cửa · M Hợp kim · O Bình oxy · $ Coin (+10) · X Két phụ\n"
                        + "H Rò năng lượng · R Lò phản ứng · E Khoang thoát hiểm",
                "S Start · D Door · M Alloy · O Oxygen · $ Coin (+10) · X Side Cache\n"
                        + "H Energy Leak · R Reactor · E Escape Pod"));
        if (mission.hasDrone()) {
            sb.append(Lang.t(" · Drone đỏ Tuần tra", " · Red Drone Patrol"));
        }
        if (mission.scenario.ordinal() >= Mission.Scenario.BLACKOUT.ordinal()
                || mission.difficulty != Mission.Difficulty.NORMAL) {
            sb.append(Lang.t(
                    "\nK Thẻ cửa · L Cửa khóa · V Mất áp · A Hồ quang · C Sàn lạnh · P Miếng vá · B Trạm oxy · N Lõi dẫn đường",
                    "\nK Keycard · L Locked · V Vacuum · A Electric Arc · C Cryo · P Patch · B O2 Station · N Nav Core"));
        }
        if (mission.scenario.ordinal() >= Mission.Scenario.BIOLAB.ordinal()) {
            sb.append(Lang.t(
                    "\n^ Bẫy gai · G Khí độc · F Tia laser · U Công tắc · 1/2 Dịch chuyển · W Ký sinh",
                    "\n^ Spikes · G Gas · F Laser · U Switch · 1/2 Portals · W Parasite"));
        }
        legend.addView(UiKit.label(ctx, sb.toString(), 12f, Palette.MUTED, false));
        root.addView(legend, UiKit.fullWidth(ctx, 0));
        return root;
    }

    View buildInventory() {
        Context ctx = app;
        Mission mission = app.currentMission();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout listBox = new LinearLayout(ctx);
        listBox.setOrientation(LinearLayout.VERTICAL);
        TextView status = UiKit.label(ctx, mission.message, 13.5f, Palette.ACCENT, false);

        Runnable refresh = () -> {
            listBox.removeAllViews();
            addInvItem(listBox, 'M', Lang.t("Hợp kim", "Alloy"), mission.scrap);
            addInvItem(listBox, 'O', Lang.t("Bình oxy", "Oxygen Tank"), mission.tanks);
            addInvItem(listBox, 'T', Lang.t("Bộ sửa chữa", "Repair Kit"), mission.kits);
            addInvItem(listBox, 'P', Lang.t("Miếng vá", "Suit Patch"), mission.patches);
            addInvItem(listBox, 'K', Lang.t("Thẻ mở cửa", "Keycard"), mission.hasKeycard() ? 1 : 0);
            addInvItem(listBox, 'N', Lang.t("Lõi dẫn đường", "Nav Core"), mission.hasNavCore() ? 1 : 0);
            addInvItem(listBox, '$', Lang.t("Coin màn này", "Run Coins"), mission.coins);
            if (listBox.getChildCount() == 0) {
                listBox.addView(UiKit.label(ctx, Lang.t("Túi đồ đang trống.", "Inventory is empty."),
                        14.5f, Palette.MUTED, false), UiKit.fullWidth(ctx, 8));
            }
            status.setText(mission.message);
        };
        refresh.run();

        LinearLayout actionCard = UiKit.card(ctx);
        actionCard.addView(UiKit.label(ctx,
                Lang.t("Bình oxy nạp tối đa 50% oxy. Miếng vá hồi tối đa 35% độ bền.",
                        "Oxygen tank restores up to 50% O2. Patch restores up to 35% suit."),
                12.5f, Palette.MUTED, false), UiKit.fullWidth(ctx, 10));
        LinearLayout btns = UiKit.row(ctx);
        btns.addView(UiKit.button(ctx, Lang.t("Dùng bình oxy [F]", "Use O2 Tank [F]"), true, () -> {
            mission.useTank();
            app.playSfx(AndroidSfx.Cue.HEAL);
            refresh.run();
        }), UiKit.weighted(ctx, 1f, 8));
        btns.addView(UiKit.button(ctx, Lang.t("Dùng miếng vá [Q]", "Use Patch [Q]"), false, () -> {
            mission.usePatch();
            app.playSfx(AndroidSfx.Cue.HEAL);
            refresh.run();
        }), UiKit.weighted(ctx, 1f, 0));
        actionCard.addView(btns, UiKit.fullWidth(ctx, 8));
        actionCard.addView(status);

        root.addView(listBox, UiKit.fullWidth(ctx, 10));
        root.addView(actionCard, UiKit.fullWidth(ctx, 0));
        return wrapScroll(ctx, root);
    }

    private void addInvItem(LinearLayout parent, char glyph, String name, int count) {
        if (count <= 0) return;
        Context ctx = app;
        LinearLayout card = UiKit.card(ctx);
        LinearLayout row = UiKit.row(ctx);
        UiKit.GlyphBadgeView icon = new UiKit.GlyphBadgeView(ctx, glyph, 0);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(UiKit.dp(ctx, 40), UiKit.dp(ctx, 40));
        iLp.setMarginEnd(UiKit.dp(ctx, 12));
        row.addView(icon, iLp);
        row.addView(UiKit.label(ctx, name, 15f, Palette.TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(UiKit.label(ctx, "×" + count, 17f, glyph == '$' ? Palette.GOLD : Palette.ACCENT, true));
        card.addView(row);
        parent.addView(card, UiKit.fullWidth(ctx, 8));
    }

    View buildObjectives() {
        Context ctx = app;
        Mission mission = app.currentMission();
        LinearLayout card = UiKit.card(ctx);
        card.addView(UiKit.label(ctx, mission.scenario.label(), 20f, Palette.ACCENT, true), UiKit.fullWidth(ctx, 10));

        String collection = mission.kits > 0 || mission.repaired
                ? Lang.t("Hoàn tất", "Done")
                : mission.scrap + Lang.t("/2 hợp kim", "/2 alloys");
        List<String> lines = new ArrayList<>();
        if (mission.scenario == Mission.Scenario.DOCK || mission.scenario == Mission.Scenario.NEXUS) {
            lines.add(mission.hasKeycard()
                    ? Lang.t("✓ Thẻ cửa  ·  Đã có", "✓ Keycard  ·  Acquired")
                    : Lang.t("• Tìm thẻ K để mở cửa ngăn khu vực.", "• Find keycard K to unlock the door."));
            lines.add(Lang.t("• Lõi dẫn đường  ·  ", "• Navigation Core  ·  ")
                    + (mission.hasNavCore() ? Lang.t("Đã có", "Acquired")
                            : Lang.t("Tìm ô N trước khi tới khoang", "Find tile N before launching")));
        } else if (mission.scenario == Mission.Scenario.BLACKOUT) {
            lines.add(mission.hasKeycard()
                    ? Lang.t("✓ Đã có thẻ. Cửa an toàn đã mở.", "✓ Keycard acquired. Security door unlocked.")
                    : Lang.t("• Tìm thẻ K để mở cửa an toàn, hoặc đi qua vùng V.",
                            "• Find keycard K to unlock the door, or cross vacuum zone V."));
        } else if (mission.scenario.ordinal() >= Mission.Scenario.GRID.ordinal()) {
            lines.add("• " + mission.scenario.briefing());
        }
        if (mission.hasLaserSwitch()) {
            lines.add(Lang.t("• Lưới laser  ·  ", "• Laser Grid  ·  ")
                    + (mission.lasersOff() ? Lang.t("Đã ngắt mạch", "Disabled")
                            : Lang.t("Tìm công tắc U để tắt laser F", "Flip switch U to disable lasers F")));
        }
        if (mission.hasPortals()) {
            lines.add(Lang.t("• Cổng lượng tử  ·  Đứng lên ô 1 hoặc 2 và nhấn E để dịch chuyển.",
                    "• Quantum Portals  ·  Stand on tile 1 or 2 and tap E to warp."));
        }
        lines.add(Lang.t("• Thu hợp kim & chế tạo bộ sửa chữa  ·  ", "• Collect alloys & craft kit  ·  ") + collection);
        lines.add(Lang.t("• Khôi phục lò phản ứng R  ·  ", "• Restore reactor R  ·  ")
                + (mission.repaired ? Lang.t("Hoàn tất", "Done") : Lang.t("Đang chờ", "Pending")));
        lines.add(Lang.t("• Đến khoang thoát hiểm E và nhấn E  ·  ", "• Reach escape pod E & tap E  ·  ")
                + (mission.repaired ? Lang.t("Đã cấp điện", "Powered") : Lang.t("Chưa có điện", "Unpowered")));
        if (mission.hasSideQuest()) {
            lines.add(Lang.t("★ Nhiệm vụ phụ  ·  ", "★ Side Quest  ·  ") + mission.scenario.sideQuest() + "  ·  "
                    + (mission.sideQuestDone()
                            ? Lang.t("Hoàn tất (+200đ, +20 Coin)", "Done (+200pts, +20 Coins)")
                            : Lang.t("Tìm két X", "Find cache X")));
        }
        if (mission.hasDrone()) {
            lines.add(Lang.t("⚠ Cảnh báo an ninh  ·  Tránh va chạm với drone tuần tra.",
                    "⚠ Security Alert  ·  Avoid patrol drones along the red dashed lane."));
        }
        if (mission.hasMonster()) {
            lines.add(Lang.t("⚠ Cảnh báo sinh vật  ·  Sinh vật ký sinh W truy đuổi ở cự ly gần và rút oxy.",
                    "⚠ Bio Alert  ·  Parasite W hunts at close range and drains oxygen."));
        }
        for (String line : lines) {
            int color = line.startsWith("★") ? Palette.GOLD
                    : line.startsWith("⚠") ? Palette.RED
                    : line.startsWith("✓") ? Palette.ACCENT : Palette.TEXT;
            card.addView(UiKit.label(ctx, line, 14f, color, false), UiKit.fullWidth(ctx, 10));
        }
        return wrapScroll(ctx, card);
    }

    View buildGuide() {
        Context ctx = app;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        addGuideCard(root, Lang.t("Điều khiển cảm ứng", "Touch Controls"), Lang.t(
                "• Dùng phím D-Pad ở góc trái (nhấn hoặc giữ) HOẶC vuốt trực tiếp trên bản đồ để di chuyển.\n"
                        + "• Nút E (hoặc chạm vào bản đồ): Nhặt vật phẩm, chế tạo, sửa lò, ngắt laser U, dịch chuyển 1–2, khởi động khoang.\n"
                        + "• Nút F: Dùng bình oxy (+50%)   ·   Nút Q: Vá giáp (+35%)\n"
                        + "• Nút X: Bắn xung EMP làm choáng Drone & Quái 4 giây.\n"
                        + "• Hỗ trợ cả bàn phím vật lý (WASD / mũi tên, E, F, Q, X, Esc).",
                "• Use the left D-Pad (tap or hold) OR swipe directly on the map to move.\n"
                        + "• E button (or tap map): Gather items, craft, repair reactor, flip U, warp 1–2, launch pod.\n"
                        + "• F button: Use oxygen tank (+50%)   ·   Q button: Patch suit (+35%)\n"
                        + "• X button: Fire EMP pulse stunning Drones & Parasites for 4s.\n"
                        + "• Hardware keyboard (WASD / Arrows, E, F, Q, X, Esc) is also supported."));
        addGuideCard(root, Lang.t("Thoát hiểm & Trang phục", "Escape & Suits"), Lang.t(
                "• Nhặt 2 hợp kim M rồi nhấn E tại lò phản ứng R để chế tạo & sửa lò ngay lập tức.\n"
                        + "• Màn 5 và 10 cần thêm lõi dẫn đường N trước khi khởi động khoang E.\n"
                        + "• Đi qua ô $ tự động nhặt +10 coin; két phụ X thưởng +1 bình oxy, +1 miếng vá, +20 coin và +200 điểm.\n"
                        + "• Qua màn 1, 3, 5, 10 mở trang phục mốc; mua thêm trang phục & EMP/Pin Oxy tại Kho trang phục.",
                "• Collect 2 alloys (M) then tap E at reactor R to craft & repair in one action.\n"
                        + "• Stages 5 & 10 also require nav core N before launching pod E.\n"
                        + "• Stepping on $ auto-collects +10 coins; side cache X gives +1 O2, +1 patch, +20 coins & +200 pts.\n"
                        + "• Stages 1, 3, 5, 10 unlock milestone suits; buy extra suits, EMP & O2 Boosters in Armory."));
        addGuideCard(root, Lang.t("Cạm bẫy & Quái vật", "Traps & Monsters"), Lang.t(
                "• O, P, B hồi oxy/giáp; K mở cửa khóa L; U ngắt lưới laser F.\n"
                        + "• Cổng 1–2 dịch chuyển tức thời qua vách ngăn.\n"
                        + "• Hồ quang A và bẫy gai ^ bật tắt theo chu kỳ; C, H, V, khí độc G và sinh vật ký sinh W rút giáp & oxy.\n"
                        + "• Từ màn 2 có Drone tuần tra dọc đường nét đứt đỏ.",
                "• O, P, B restore O2/suit; K unlocks door L; U kills laser grid F.\n"
                        + "• Portals 1–2 warp instantly across bulkheads.\n"
                        + "• Arcs A and spikes ^ cycle on timers; C, H, V, toxic gas G, and parasite W drain suit & O2.\n"
                        + "• Stage 2+ patrol drones damage on contact along the red dashed lane."));
        addGuideCard(root, Lang.t("Độ khó & Tài khoản Offline", "Difficulty & Offline Accounts"), Lang.t(
                "• Dễ (-1% oxy/s): Thêm trạm oxy đầu màn, hư hại nhẹ, quái chậm.\n"
                        + "• Thường (-2% oxy/s): Trải nghiệm tiêu chuẩn.\n"
                        + "• Khó (-3% oxy/s): Khởi đầu 85% oxy, 80% giáp, ít bình oxy và bẫy gắt hơn.\n"
                        + "• Đăng ký tài khoản ngay trên máy (không cần mạng) để mở đủ 10 màn, lưu tiến độ và đua BXH!",
                "• Easy (-1% O2/s): Extra entrance O2 station, lighter damage, slower parasites.\n"
                        + "• Normal (-2% O2/s): Standard survival layout.\n"
                        + "• Hard (-3% O2/s): Starts at 85% O2, 80% suit, fewer tanks, deadlier traps.\n"
                        + "• Register an offline account on your phone to unlock all 10 stages, save runs & join the Leaderboard!"));
        return wrapScroll(ctx, root);
    }

    private void addGuideCard(LinearLayout parent, String heading, String body) {
        Context ctx = app;
        LinearLayout card = UiKit.card(ctx);
        card.addView(UiKit.label(ctx, heading, 16f, Palette.ACCENT, true), UiKit.fullWidth(ctx, 6));
        TextView tv = UiKit.label(ctx, body, 13.5f, Palette.MUTED, false);
        tv.setLineSpacing(0f, 1.25f);
        card.addView(tv);
        parent.addView(card, UiKit.fullWidth(ctx, 10));
    }

    View buildSettings() {
        Context ctx = app;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // Language
        LinearLayout langCard = UiKit.card(ctx);
        langCard.addView(UiKit.label(ctx, Lang.t("Ngôn ngữ / Language", "Language / Ngôn ngữ"),
                15.5f, Palette.TEXT, true), UiKit.fullWidth(ctx, 8));
        LinearLayout langRow = UiKit.row(ctx);
        langRow.addView(UiKit.button(ctx, Lang.Language.VI.label, Lang.current() == Lang.Language.VI, () -> {
            Lang.set(Lang.Language.VI);
            app.open(MainActivity.Screen.SETTINGS);
        }), UiKit.weighted(ctx, 1f, 8));
        langRow.addView(UiKit.button(ctx, Lang.Language.EN.label, Lang.current() == Lang.Language.EN, () -> {
            Lang.set(Lang.Language.EN);
            app.open(MainActivity.Screen.SETTINGS);
        }), UiKit.weighted(ctx, 1f, 0));
        langCard.addView(langRow);
        root.addView(langCard, UiKit.fullWidth(ctx, 10));

        // Info & Extras
        LinearLayout extraCard = UiKit.card(ctx);
        extraCard.addView(UiKit.label(ctx, Lang.t("Thông tin & Tiện ích", "Info & Extras"),
                15.5f, Palette.TEXT, true), UiKit.fullWidth(ctx, 8));
        LinearLayout extraRow = UiKit.row(ctx);
        extraRow.addView(UiKit.compactButton(ctx, Lang.t("Hướng dẫn", "Guide"), false,
                () -> app.showDetail(MainActivity.Screen.HELP, MainActivity.Screen.SETTINGS)), UiKit.weighted(ctx, 1f, 6));
        extraRow.addView(UiKit.compactButton(ctx, Lang.t("Nhật ký", "Logs"), false,
                () -> app.showDetail(MainActivity.Screen.LOGS, MainActivity.Screen.SETTINGS)), UiKit.weighted(ctx, 1f, 6));
        extraRow.addView(UiKit.compactButton(ctx, Lang.t("Xếp hạng", "Rank"), false,
                () -> app.showDetail(MainActivity.Screen.RANK, MainActivity.Screen.SETTINGS)), UiKit.weighted(ctx, 1f, 0));
        extraCard.addView(extraRow);
        root.addView(extraCard, UiKit.fullWidth(ctx, 10));

        // Display & Controls
        LinearLayout displayCard = UiKit.card(ctx);
        displayCard.addView(UiKit.label(ctx, Lang.t("Hiển thị & Điều khiển", "Display & Controls"),
                15.5f, Palette.TEXT, true), UiKit.fullWidth(ctx, 8));

        CheckBox coordsCb = UiKit.checkBox(ctx,
                Lang.t("Hiện tọa độ lưới trên bản đồ", "Show map grid coordinates"),
                app.isCoordinates(), Palette.TEXT);
        coordsCb.setOnCheckedChangeListener((b, checked) -> app.setCoordinates(checked));

        CheckBox fogCb = UiKit.checkBox(ctx,
                Lang.t("Chế độ Đèn pin / Tầm nhìn tối (Fog of War)", "Flashlight / Fog of War mode"),
                app.isFogOfWar(), Palette.TEXT);
        fogCb.setOnCheckedChangeListener((b, checked) -> app.setFogOfWar(checked));

        CheckBox dpadCb = UiKit.checkBox(ctx,
                Lang.t("Hiện cụm phím D-Pad trên màn hình (luôn hỗ trợ vuốt)",
                        "Show on-screen D-Pad (swipe always active)"),
                app.isShowDpad(), Palette.TEXT);
        dpadCb.setOnCheckedChangeListener((b, checked) -> app.setShowDpad(checked));

        displayCard.addView(coordsCb, UiKit.fullWidth(ctx, 4));
        displayCard.addView(fogCb, UiKit.fullWidth(ctx, 4));
        displayCard.addView(dpadCb, UiKit.fullWidth(ctx, 0));
        root.addView(displayCard, UiKit.fullWidth(ctx, 10));

        // Audio
        LinearLayout audioCard = UiKit.card(ctx);
        audioCard.addView(UiKit.label(ctx, Lang.t("Âm thanh", "Audio"),
                15.5f, Palette.TEXT, true), UiKit.fullWidth(ctx, 8));

        AndroidSoundtrack soundtrack = app.getSoundtrack();
        AndroidSfx sfx = app.getSfx();

        CheckBox musicCb = UiKit.checkBox(ctx,
                Lang.t("Bật nhạc nền (CC0 MIDI)", "Enable background music (CC0 MIDI)"),
                soundtrack.isEnabled(), Palette.TEXT);
        TextView musicLbl = UiKit.label(ctx, "", 13f, Palette.MUTED, true);
        UiKit.MeterBar musicBar = new UiKit.MeterBar(ctx);
        Button mDown = UiKit.compactButton(ctx, "−", false, () -> app.adjustMusicVolume(-AndroidSoundtrack.VOLUME_STEP));
        Button mUp = UiKit.compactButton(ctx, "+", false, () -> app.adjustMusicVolume(AndroidSoundtrack.VOLUME_STEP));

        CheckBox sfxCb = UiKit.checkBox(ctx,
                Lang.t("Bật hiệu ứng âm thanh (SFX)", "Enable sound effects (SFX)"),
                sfx.isEnabled(), Palette.TEXT);
        TextView sfxLbl = UiKit.label(ctx, "", 13f, Palette.MUTED, true);
        UiKit.MeterBar sfxBar = new UiKit.MeterBar(ctx);
        Button sDown = UiKit.compactButton(ctx, "−", false, () -> app.adjustSfxVolume(-AndroidSfx.VOLUME_STEP));
        Button sUp = UiKit.compactButton(ctx, "+", false, () -> app.adjustSfxVolume(AndroidSfx.VOLUME_STEP));

        Runnable refreshAudio = () -> {
            int mv = soundtrack.volume();
            boolean ma = soundtrack.isAudible();
            musicCb.setChecked(soundtrack.isEnabled());
            musicLbl.setText(Lang.t("Âm lượng nhạc nền: ", "Music Volume: ") + mv + "%"
                    + (ma ? "" : Lang.t(" (Tắt)", " (Off)")));
            musicBar.setState(mv, 100, ma ? Palette.ACCENT : Palette.MUTED, mv + "%");
            mDown.setEnabled(mv > 0);
            mUp.setEnabled(!soundtrack.isEnabled() || mv < 100);

            int sv = sfx.volume();
            boolean sa = sfx.isAudible();
            sfxCb.setChecked(sfx.isEnabled());
            sfxLbl.setText(Lang.t("Âm lượng SFX: ", "SFX Volume: ") + sv + "%"
                    + (sa ? "" : Lang.t(" (Tắt)", " (Off)")));
            sfxBar.setState(sv, 100, sa ? Palette.GOLD : Palette.MUTED, sv + "%");
            sDown.setEnabled(sv > 0);
            sUp.setEnabled(!sfx.isEnabled() || sv < 100);
        };
        musicCb.setOnClickListener(v -> {
            soundtrack.setEnabled(musicCb.isChecked());
            refreshAudio.run();
        });
        sfxCb.setOnClickListener(v -> {
            sfx.setEnabled(sfxCb.isChecked());
            refreshAudio.run();
            if (sfx.isAudible()) sfx.play(AndroidSfx.Cue.PICKUP);
        });
        app.setAudioRefresher(refreshAudio);
        refreshAudio.run();

        LinearLayout mRow = UiKit.row(ctx);
        mRow.addView(mDown, new LinearLayout.LayoutParams(UiKit.dp(ctx, 48), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(0, UiKit.dp(ctx, 24), 1f);
        mbLp.setMarginStart(UiKit.dp(ctx, 8));
        mbLp.setMarginEnd(UiKit.dp(ctx, 8));
        mRow.addView(musicBar, mbLp);
        mRow.addView(mUp, new LinearLayout.LayoutParams(UiKit.dp(ctx, 48), ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout sRow = UiKit.row(ctx);
        sRow.addView(sDown, new LinearLayout.LayoutParams(UiKit.dp(ctx, 48), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(0, UiKit.dp(ctx, 24), 1f);
        sbLp.setMarginStart(UiKit.dp(ctx, 8));
        sbLp.setMarginEnd(UiKit.dp(ctx, 8));
        sRow.addView(sfxBar, sbLp);
        sRow.addView(sUp, new LinearLayout.LayoutParams(UiKit.dp(ctx, 48), ViewGroup.LayoutParams.WRAP_CONTENT));

        audioCard.addView(musicCb, UiKit.fullWidth(ctx, 4));
        audioCard.addView(musicLbl, UiKit.fullWidth(ctx, 4));
        audioCard.addView(mRow, UiKit.fullWidth(ctx, 10));
        audioCard.addView(sfxCb, UiKit.fullWidth(ctx, 4));
        audioCard.addView(sfxLbl, UiKit.fullWidth(ctx, 4));
        audioCard.addView(sRow, UiKit.fullWidth(ctx, 8));
        audioCard.addView(UiKit.label(ctx,
                Lang.t("Bản nhạc hiện tại: ", "Current track: ")
                        + AndroidSoundtrack.title(soundtrack.currentResource()),
                12f, Palette.MUTED, false));
        root.addView(audioCard, UiKit.fullWidth(ctx, 10));

        // Local SQLite status card
        LinearLayout dbCard = UiKit.card(ctx);
        dbCard.addView(UiKit.label(ctx, Lang.t("Lưu trữ cục bộ (SQLite Android)", "Local Storage (Android SQLite)"),
                15f, Palette.TEXT, true), UiKit.fullWidth(ctx, 4));
        dbCard.addView(UiKit.label(ctx,
                Lang.t("Hoạt động 100% offline trên điện thoại · Số tài khoản trên máy: ",
                        "100% offline on-device storage · Accounts on device: ") + app.getDb().countPlayers(),
                12.5f, Palette.ACCENT, false));
        root.addView(dbCard, UiKit.fullWidth(ctx, 0));

        return wrapScroll(ctx, root);
    }

    View buildLoad() {
        Context ctx = app;
        LocalDatabase.Player player = app.currentPlayer();
        List<LocalDatabase.SavedRun> runs = app.getDb().runs(player, true);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        if (runs.isEmpty()) {
            LinearLayout card = UiKit.card(ctx);
            card.addView(UiKit.label(ctx, Lang.t("Chưa có lượt chơi đã lưu.", "No saved runs found."),
                    15f, Palette.MUTED, false));
            root.addView(card, UiKit.fullWidth(ctx, 0));
            return wrapScroll(ctx, root);
        }

        TextView status = UiKit.label(ctx,
                Lang.t("Chọn một lượt lưu để tiếp tục hoặc xóa.", "Tap a saved run to resume or delete."),
                13f, Palette.MUTED, false);
        root.addView(status, UiKit.fullWidth(ctx, 10));

        for (LocalDatabase.SavedRun saved : runs) {
            LinearLayout card = UiKit.card(ctx);
            card.addView(UiKit.label(ctx, saved.scenarioLabel() + "  ·  "
                    + Mission.Difficulty.valueOf(saved.difficulty).label(), 15.5f, Palette.TEXT, true),
                    UiKit.fullWidth(ctx, 2));
            card.addView(UiKit.label(ctx, saved.updated + " UTC", 12f, Palette.MUTED, false),
                    UiKit.fullWidth(ctx, 8));

            LinearLayout btns = UiKit.row(ctx);
            btns.addView(UiKit.compactButton(ctx, Lang.t("Tiếp tục", "Resume"), true, () -> {
                try {
                    Mission restored = Mission.restore(saved.id, saved.checkpoint);
                    app.resumeSavedMission(restored, saved.checkpoint);
                } catch (IllegalArgumentException err) {
                    status.setTextColor(Palette.RED);
                    status.setText(Lang.t("Dữ liệu lượt chơi bị hỏng hoặc không tương thích.",
                            "This saved run is corrupted or incompatible."));
                }
            }), UiKit.weighted(ctx, 1f, 8));
            btns.addView(UiKit.compactButton(ctx, Lang.t("Xóa", "Delete"), false, () -> {
                new AlertDialog.Builder(ctx)
                        .setTitle(Lang.t("Xóa lượt lưu", "Delete Saved Run"))
                        .setMessage(Lang.t("Xóa vĩnh viễn lượt lưu này?", "Permanently delete this saved run?"))
                        .setPositiveButton(Lang.t("Xóa", "Delete"), (d, w) -> {
                            app.getDb().deleteRun(player, saved.id);
                            app.open(MainActivity.Screen.LOAD);
                        })
                        .setNegativeButton(Lang.t("Hủy", "Cancel"), null)
                        .show();
            }), UiKit.weighted(ctx, 1f, 0));
            card.addView(btns);
            root.addView(card, UiKit.fullWidth(ctx, 8));
        }
        return wrapScroll(ctx, root);
    }

    View buildHistory() {
        Context ctx = app;
        LocalDatabase.Player player = app.currentPlayer();
        List<LocalDatabase.SavedRun> runs = app.getDb().runs(player, false);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        if (runs.isEmpty()) {
            LinearLayout card = UiKit.card(ctx);
            card.addView(UiKit.label(ctx, Lang.t("Chưa có lịch sử nhiệm vụ.", "No mission history yet."),
                    15f, Palette.MUTED, false));
            root.addView(card, UiKit.fullWidth(ctx, 0));
            return wrapScroll(ctx, root);
        }

        for (LocalDatabase.SavedRun run : runs) {
            boolean won = "WON".equals(run.status);
            LinearLayout card = UiKit.card(ctx, Palette.PANEL, won ? Palette.ACCENT : Palette.LINE);
            LinearLayout top = UiKit.row(ctx);
            top.addView(UiKit.label(ctx, run.scenarioLabel(), 15f, Palette.TEXT, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(UiKit.label(ctx,
                    won ? Lang.t("Thoát hiểm", "Escaped") : Lang.t("Thất bại", "Failed"),
                    13f, won ? Palette.ACCENT : Palette.RED, true));
            card.addView(top, UiKit.fullWidth(ctx, 4));

            LinearLayout bot = UiKit.row(ctx);
            bot.addView(UiKit.label(ctx,
                    Mission.Difficulty.valueOf(run.difficulty).label() + "  ·  " + run.updated + " UTC",
                    12f, Palette.MUTED, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            bot.addView(UiKit.monoLabel(ctx, run.score + Lang.t(" đ", " pts"), 13.5f, Palette.GOLD));
            card.addView(bot);
            root.addView(card, UiKit.fullWidth(ctx, 8));
        }
        return wrapScroll(ctx, root);
    }

    View buildLeaderboard() {
        Context ctx = app;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout filterCard = UiKit.card(ctx);
        String[] stageOptions = new String[Mission.Scenario.values().length + 1];
        stageOptions[0] = Lang.t("Tất cả màn (1–10)", "All Stages (1–10)");
        for (Mission.Scenario s : Mission.Scenario.values()) {
            stageOptions[s.ordinal() + 1] = (s.ordinal() + 1) + ". " + s.label();
        }
        String[] diffOptions = new String[Mission.Difficulty.values().length + 1];
        diffOptions[0] = Lang.t("Tất cả độ khó", "All Difficulties");
        for (Mission.Difficulty d : Mission.Difficulty.values()) {
            diffOptions[d.ordinal() + 1] = d.label();
        }

        Spinner stageSpin = styledSpinner(ctx, stageOptions);
        Spinner diffSpin = styledSpinner(ctx, diffOptions);
        filterCard.addView(stageSpin, UiKit.fullWidth(ctx, 8));
        filterCard.addView(diffSpin, UiKit.fullWidth(ctx, 0));
        root.addView(filterCard, UiKit.fullWidth(ctx, 10));

        LinearLayout rowsBox = new LinearLayout(ctx);
        rowsBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(rowsBox, UiKit.fullWidth(ctx, 0));

        Runnable reload = () -> {
            rowsBox.removeAllViews();
            int sIdx = stageSpin.getSelectedItemPosition();
            int dIdx = diffSpin.getSelectedItemPosition();
            Mission.Scenario sFilter = sIdx > 0 ? Mission.Scenario.values()[sIdx - 1] : null;
            Mission.Difficulty dFilter = dIdx > 0 ? Mission.Difficulty.values()[dIdx - 1] : null;
            List<String[]> rows = app.getDb().leaderboard(sFilter, dFilter);
            if (rows.isEmpty()) {
                LinearLayout empty = UiKit.card(ctx);
                empty.addView(UiKit.label(ctx,
                        Lang.t("Chưa có kỷ lục phù hợp bộ lọc.\nHãy đăng nhập, thắng một màn và bấm Lưu kết quả!",
                                "No matching records yet.\nSign in, clear a stage, and tap Save Result!"),
                        13.5f, Palette.MUTED, false));
                rowsBox.addView(empty, UiKit.fullWidth(ctx, 0));
                return;
            }
            for (String[] row : rows) {
                int rank = Integer.parseInt(row[0]);
                int accent = rank == 1 ? Palette.GOLD : (rank == 2 ? Palette.ACCENT : Palette.TEXT);
                LinearLayout card = UiKit.card(ctx, Palette.PANEL, rank == 1 ? Palette.GOLD : Palette.LINE);
                LinearLayout r = UiKit.row(ctx);
                r.addView(UiKit.monoLabel(ctx, String.format(Locale.ROOT, "#%-2d", rank), 15f, accent),
                        new LinearLayout.LayoutParams(UiKit.dp(ctx, 44), ViewGroup.LayoutParams.WRAP_CONTENT));
                r.addView(UiKit.label(ctx, row[1], 15f, Palette.TEXT, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                r.addView(UiKit.monoLabel(ctx, row[2] + Lang.t(" đ", " pts"), 15f, Palette.GOLD));
                card.addView(r);
                rowsBox.addView(card, UiKit.fullWidth(ctx, 6));
            }
        };

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                reload.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        stageSpin.setOnItemSelectedListener(listener);
        diffSpin.setOnItemSelectedListener(listener);
        reload.run();
        return wrapScroll(ctx, root);
    }

    private Spinner styledSpinner(Context ctx, String[] items) {
        Spinner spinner = new Spinner(ctx);
        spinner.setBackground(UiKit.roundedBox(ctx, Palette.BG, Palette.LINE, 8f, 1.2f));
        spinner.setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 6), UiKit.dp(ctx, 10), UiKit.dp(ctx, 6));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(Palette.TEXT);
                tv.setTextSize(14f);
                tv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
                return tv;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setBackgroundColor(Palette.PANEL);
                tv.setTextColor(Palette.TEXT);
                tv.setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 12), UiKit.dp(ctx, 14), UiKit.dp(ctx, 12));
                return tv;
            }
        };
        spinner.setAdapter(adapter);
        return spinner;
    }

    private ScrollView wrapScroll(Context ctx, View child) {
        ScrollView sv = new ScrollView(ctx);
        sv.setFillViewport(true);
        sv.addView(child, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }
}
