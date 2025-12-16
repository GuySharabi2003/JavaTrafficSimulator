# runs the streamlit log analyzer UI
# alternatively, install the "requirements.txt" and run "streamlit run log_analyzer.py"
import os
import subprocess

print("\nThis code will install required packages if they are not already installed.")
print("It's recommended to run this script inside a virtual environment.")
input("Press Enter to continue...")


try:
    subprocess.run(["pip", "install", "-r", "requirements.txt"], check=True)
    subprocess.run(["streamlit", "run", "log_analyzer.py"], check=True)
except Exception as e:
    print(f"Failed to run Streamlit app: {e}")
    subprocess.run(["pip", "install", "-r", "./scripts/requirements.txt"], check=True)
    subprocess.run(["streamlit", "run", "./scripts/log_analyzer.py"], check=True)