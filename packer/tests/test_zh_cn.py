"""Unit tests for the Simplified Chinese UI dictionary and ZhCnCore translator."""
import shutil
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
TSV = REPO / 'app/src/main/assets/i18n/zh_cn.tsv'
SRC = REPO / 'app/src/main/java/dev/peanuts/ui/ZhCnCore.java'
TEST = REPO / 'app/src/jvmtest/java/dev/peanuts/ui/ZhCnJvmTest.java'
XML_BASE = REPO / 'app/src/main/res/values/strings.xml'
XML_ZH = REPO / 'app/src/main/res/values-zh/strings.xml'
XML_ZH_CN = REPO / 'app/src/main/res/values-zh-rCN/strings.xml'


class DictionaryTest(unittest.TestCase):
    def test_tsv_integrity(self):
        self.assertTrue(TSV.is_file(), f'missing {TSV}')
        seen = set()
        for lineno, line in enumerate(TSV.read_text(encoding='utf-8').splitlines(), 1):
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            self.assertEqual(len(parts), 2, f'line {lineno}: expected 2 columns: {line!r}')
            k, v = parts
            self.assertTrue(k and v, f'line {lineno}: empty key or value')
            self.assertNotIn(k, seen, f'line {lineno}: duplicate key {k!r}')
            seen.add(k)
        self.assertGreater(len(seen), 2200, 'dictionary should contain >2200 entries for 0.2.3')

    def test_android_xml_resources_match(self):
        base_keys = {el.attrib['name'] for el in ET.parse(XML_BASE).getroot().findall('string')}
        for p in (XML_ZH, XML_ZH_CN):
            self.assertTrue(p.is_file(), f'missing {p}')
            keys = {el.attrib['name'] for el in ET.parse(p).getroot().findall('string')}
            self.assertEqual(keys, base_keys, f'{p.name} keys mismatch')


@unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'no JDK')
class TranslatorTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = Path(tempfile.mkdtemp(prefix='zhcn_'))
        subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(cls.tmp / 'classes'), str(SRC), str(TEST)], check=True)

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp, ignore_errors=True)

    def translate(self, *samples):
        r = subprocess.run(
            ['java', '-Dfile.encoding=UTF-8', '-cp', str(self.tmp / 'classes'),
             'dev.peanuts.ui.ZhCnJvmTest', str(TSV), *samples],
            capture_output=True, text=True, encoding='utf-8', check=True,
        )
        lines = r.stdout.splitlines()
        return lines[1:]

    def test_exact_dynamic_and_guards(self):
        samples = [
            'Settings',
            '●  Ready',
            'Default (Docked)',
            'Step 2 of 5, 42 %',
            'Building Mario Kart 8 Deluxe',
            '12 games',
            'Played 2h 15m',
            '01007EF00011E000',
            'DM_VK_DRIVER=system',
            '/storage/emulated/0/Games',
            'https://github.com/igawa6/peanuts-native',
            '中文文本保持不变',
            'Docked\nHandheld',
            'Console mode: Docked',
            'Set up',
            'Ready, with limits',
            '4 games run with less here.',
            'Graphics self-test running (600 frames, about 10 s)',
            'PASS (return code 0)',
            'The last build stopped',
            'Making shaders for this phone stopped on an unexpected error. Tap Retry. If it stops again, share the build log with a bug report.',
            'Base v12',
            '2 found',
            'Needs about 20.9 GB. 147.1 GB are free there.',
            'Version 1.1.1, 2.9 MB, not installed',
            'About 8 minutes',
            'WHERE AND HOW',
            # 0.2.3 features
            'Build kits',
            'Import .pnk kit',
            'Save timeline',
            'Session card',
            'Learn shaders while playing',
            'Frame generation options',
            'The GPU is at its limit',
            'Tested on your GPU',
            'Tested on Adreno 8xx',
            'Needs Turnip',
            'All tests (4)',
            'Playing for 42 min',
            'Default (Settings: ZeroFG)',
            "This phone's GPU is Adreno 840. Look for drivers made for Adreno 8xx.",
            'Go back to 1.3.8',
            'Joined 4 min ago',
        ]
        out = dict(zip(samples, self.translate(*samples)))
        self.assertEqual(out['Settings'], '设置')
        self.assertEqual(out['Set up'], '开始设置')
        self.assertEqual(out['Ready, with limits'], '基本就绪（存在限制）')
        self.assertEqual(out['4 games run with less here.'], '有 4 款游戏在此设备上功能受限。')
        self.assertEqual(out['Graphics self-test running (600 frames, about 10 s)'], '图形自检运行中（共 600 帧，约 10 秒）')
        self.assertEqual(out['PASS (return code 0)'], '通过（返回码 0）')
        self.assertEqual(out['The last build stopped'], '上次构建已停止')
        self.assertEqual(out['Making shaders for this phone stopped on an unexpected error. Tap Retry. If it stops again, share the build log with a bug report.'],
                         '为本机编译着色器遇到意外错误并停止。请点击「重试」；如果再次失败，请分享构建日志反馈问题。')
        self.assertEqual(out['Base v12'], '本体 v12')
        self.assertEqual(out['2 found'], '找到 2 个')
        self.assertEqual(out['Needs about 20.9 GB. 147.1 GB are free there.'], '约需 20.9 GB，当前可用 147.1 GB。')
        self.assertEqual(out['Version 1.1.1, 2.9 MB, not installed'], '版本 1.1.1，2.9 MB，未安装')
        self.assertEqual(out['About 8 minutes'], '约 8 分钟')
        self.assertEqual(out['WHERE AND HOW'], '构建位置与选项')
        self.assertEqual(out['●  Ready'], '●  就绪')
        self.assertEqual(out['Default (Docked)'], '默认（底座模式）')
        self.assertEqual(out['Step 2 of 5, 42 %'], '第 2/5 步，42%')
        self.assertEqual(out['Building Mario Kart 8 Deluxe'], '正在构建 Mario Kart 8 Deluxe')
        self.assertEqual(out['12 games'], '12 款游戏')
        self.assertEqual(out['Played 2h 15m'], '已游玩 2 小时 15 分钟')
        # 0.2.3 assertions
        self.assertEqual(out['Build kits'], '构建套件 (Build Kits)')
        self.assertEqual(out['Import .pnk kit'], '导入 .pnk 套件')
        self.assertEqual(out['Save timeline'], '存档时间线')
        self.assertEqual(out['Session card'], '本次战绩卡')
        self.assertEqual(out['Learn shaders while playing'], '游玩时学习着色器')
        self.assertEqual(out['Frame generation options'], '帧生成选项')
        self.assertEqual(out['The GPU is at its limit'], 'GPU 已达性能瓶颈')
        self.assertEqual(out['Tested on your GPU'], '已在你的 GPU 上实测')
        self.assertEqual(out['Tested on Adreno 8xx'], '已在 Adreno 8xx 上实测')
        self.assertEqual(out['Needs Turnip'], '需要 Turnip 驱动')
        self.assertEqual(out['All tests (4)'], '全部测试（4）')
        self.assertEqual(out['Playing for 42 min'], '已游玩 42 分钟')
        self.assertEqual(out['Default (Settings: ZeroFG)'], '默认（全局设置：ZeroFG）')
        self.assertEqual(out["This phone's GPU is Adreno 840. Look for drivers made for Adreno 8xx."],
                         '本机 GPU 为 Adreno 840。请选择适配 Adreno 8xx 的驱动。')
        self.assertEqual(out['Go back to 1.3.8'], '回退至 1.3.8')
        self.assertEqual(out['Joined 4 min ago'], '4 分钟前加入')
        # Safety guards: must stay untouched
        self.assertEqual(out['01007EF00011E000'], '01007EF00011E000')
        self.assertEqual(out['DM_VK_DRIVER=system'], 'DM_VK_DRIVER=system')
        self.assertEqual(out['/storage/emulated/0/Games'], '/storage/emulated/0/Games')
        self.assertEqual(out['https://github.com/igawa6/peanuts-native'], 'https://github.com/igawa6/peanuts-native')
        # Idempotent on Chinese
        self.assertEqual(out['中文文本保持不变'], '中文文本保持不变')
        # Multi-line and key-value
        self.assertEqual(out['Docked\nHandheld'], '底座模式\\n掌机模式')
        self.assertEqual(out['Console mode: Docked'], '运行模式：底座模式')


if __name__ == '__main__':
    unittest.main()
