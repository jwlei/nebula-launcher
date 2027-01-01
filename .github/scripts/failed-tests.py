"""Names the tests that failed, and the ones that left themselves out.

Gradle only says "There were failing tests". Each failed test becomes an
annotation of the run, with its stack trace in the log. A device test that
skips itself (an assumption that doesn't hold) passes as far as Gradle is
concerned, and Android's results list it as a failure: it is named on its own,
so that it can't stay unnoticed on a green run.

Usage: failed-tests.py <error|warning> <folder of test results>...
"""
import glob
import sys
import xml.etree.ElementTree as ET

ASSUMPTION = 'AssumptionViolatedException'


def read(folders):
    """(name, text) of each failed test, and of each that skipped itself."""
    failed, skipped = [], []
    for folder in folders:
        for path in sorted(glob.glob(f'{folder}/**/TEST-*.xml', recursive=True)):
            for case in ET.parse(path).iter('testcase'):
                name = f"{case.get('classname')}.{case.get('name')}"
                for problem in case.findall('failure') + case.findall('error'):
                    text = (problem.text or problem.get('message') or '').strip()
                    (skipped if ASSUMPTION in text.split('\n')[0] else failed).append((name, text))
    return failed, skipped


def escaped(text):
    return text.replace('%', '%25').replace('\r', '').replace('\n', '%0A')


def main(level, folders):
    failed, skipped = read(folders)
    for name, text in failed:
        print(f"::{level} title={name}::{escaped(text.split(chr(10))[0])}")
        print(text)
    if skipped:
        lines = [f"{name}: {text.split(chr(10))[0].split(': ', 1)[-1]}" for name, text in skipped]
        print(f"::notice title={len(lines)} device tests skipped themselves::{escaped(chr(10).join(lines))}")


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2:])
