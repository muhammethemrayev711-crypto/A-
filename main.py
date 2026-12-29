"""Aydawer AI - Python (Kivy) uygulaması. Arayüz www/index.html içinden aynen yüklenir."""
import os

from android.activity import bind as activity_bind
from android.permissions import Permission, request_permissions
from android.runnable import run_on_ui_thread
from jnius import autoclass
from kivy.app import App
from kivy.uix.widget import Widget

PythonActivity = autoclass("org.kivy.android.PythonActivity")
WebShell = autoclass("org.aydawer.web.WebShell")
WWW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "www")


class AydawerApp(App):
    started = False

    def build(self):
        activity_bind(on_activity_result=self.on_file_result)
        return Widget()

    def on_start(self):
        # İzinler açılışta sorulur; reddedilse de uygulama açılır.
        request_permissions(
            [Permission.CAMERA, Permission.RECORD_AUDIO],
            lambda permissions, results: self.open_web(),
        )

    @run_on_ui_thread
    def open_web(self):
        if not self.started:
            self.started = True
            WebShell.start(PythonActivity.mActivity, WWW)

    def on_file_result(self, request_code, result_code, data):
        WebShell.onResult(request_code, result_code, data)

    def on_pause(self):
        return True


if __name__ == "__main__":
    AydawerApp().run()
