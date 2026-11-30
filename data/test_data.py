"""Kept only so old commands still work. The single test entry point is tests/test_data.py."""
import os, runpy, sys
sys.exit(runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "tests", "test_data.py"), run_name="__main__") and 0)
