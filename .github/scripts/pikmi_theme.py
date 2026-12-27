#!/usr/bin/env python3
"""Своё оформление (темы, цвет, обои, шрифт, скругление) для каждого аккаунта.

Запускать после pikmi_settings.py. Идемпотентен.
"""
import shutil
import sys
from pathlib import Path

sys.dont_write_bytecode = True
from pikmi_settings import J, patch

SRC = Path(__file__).resolve().parent / "theme_java"


def main():
    shutil.copyfile(SRC / "PikmiTheme.java", J / "messenger/PikmiTheme.java")

    theme = J / "ui/ActionBar/Theme.java"
    anchor = "    public static ThemeInfo getCurrentTheme() {\n"
    patch(theme, anchor, (SRC / "ThemeMethods.java").read_text(encoding="utf-8") + anchor, marker="PG_THEME_PROFILE")
    patch(theme,
          "            WallpaperFiles.userPicture(fileName).delete();\n"
          "            WallpaperFiles.userPicture(originalFileName).delete();\n",
          "            if (!org.telegram.messenger.PikmiTheme.isWallpaperUsedElsewhere(fileName)) { // PG_THEME_FILES\n"
          "                WallpaperFiles.userPicture(fileName).delete();\n"
          "            }\n"
          "            if (!org.telegram.messenger.PikmiTheme.isWallpaperUsedElsewhere(originalFileName)) {\n"
          "                WallpaperFiles.userPicture(originalFileName).delete();\n"
          "            }\n",
          marker="PG_THEME_FILES")

    launch = J / "ui/LaunchActivity.java"
    # перед сменой — закрепить текущее оформление за старым аккаунтом, после — загрузить новое
    patch(launch,
          "        switchingAccount = true;\n",
          "        org.telegram.messenger.PikmiTheme.sync(); // PG_THEME_BEFORE\n"
          "        switchingAccount = true;\n",
          marker="PG_THEME_BEFORE")
    patch(launch,
          "        UserConfig.getInstance(0).saveConfig(false);\n\n        checkCurrentAccount();\n",
          "        UserConfig.getInstance(0).saveConfig(false);\n\n        checkCurrentAccount();\n"
          "        org.telegram.messenger.PikmiTheme.sync(); // PG_THEME_AFTER\n",
          marker="PG_THEME_AFTER")
    # аккаунт могли сменить в обход switchToAccount
    patch(launch,
          "    protected void onResume() {\n        super.onResume();\n",
          "    protected void onResume() {\n        super.onResume();\n"
          "        if (org.telegram.messenger.PikmiTheme.sync()) rebuildAllFragments(true); // PG_THEME_RESUME\n",
          marker="PG_THEME_RESUME")
    # выход из открытого аккаунта
    patch(J / "messenger/MessagesController.java",
          "                    UserConfig.selectedAccount = account;\n"
          "                    UserConfig.getInstance(0).saveConfig(false);\n",
          "                    UserConfig.selectedAccount = account;\n"
          "                    UserConfig.getInstance(0).saveConfig(false);\n"
          "                    PikmiTheme.sync(); // PG_THEME_LOGOUT\n",
          marker="PG_THEME_LOGOUT")

    # переключатель в "Настройках Pikmi"
    settings = J / "ui/PikmiSettingsActivity.java"
    patch(settings, "    private static final int ID_BATTERY = 4;\n",
          "    private static final int ID_BATTERY = 4;\n    private static final int ID_THEME = 5;\n",
          marker="ID_THEME = 5")
    patch(settings,
          '        rows.add(new Row(TYPE_HEADER, 0, 0, "Уведомления без задержки"));\n',
          '        rows.add(new Row(TYPE_HEADER, 0, 0, "Оформление"));\n'
          '        rows.add(new Row(TYPE_CHECK, ID_THEME, 0, "Своя тема у каждого аккаунта"));\n'
          '        rows.add(new Row(TYPE_INFO, 0, 0, "Дневная и ночная темы, цвет, обои, размер шрифта и скругление сообщений запоминаются отдельно для каждого аккаунта. Выберите аккаунт и настройте его как обычно. Если выключить, у всех останется текущее оформление."));\n'
          '        rows.add(new Row(TYPE_HEADER, 0, 0, "Уведомления без задержки"));\n',
          marker="ID_THEME, 0")
    patch(settings,
          "            if (row.id == ID_FULLSCREEN) {\n                PikmiFullscreen.setEnabled",
          "            if (row.id == ID_THEME) {\n"
          "                org.telegram.messenger.PikmiTheme.setEnabled(value);\n"
          "            } else if (row.id == ID_FULLSCREEN) {\n                PikmiFullscreen.setEnabled",
          marker="PikmiTheme.setEnabled")
    patch(settings,
          "    private boolean isChecked(Row row) {\n",
          "    private boolean isChecked(Row row) {\n"
          "        if (row.id == ID_THEME) {\n"
          "            return org.telegram.messenger.PikmiTheme.isEnabled();\n"
          "        }\n",
          marker="PikmiTheme.isEnabled")

    print("Готово: своё оформление для каждого аккаунта")


if __name__ == "__main__":
    main()
