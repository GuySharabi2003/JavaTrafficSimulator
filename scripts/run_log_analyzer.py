# runs the streamlit log analyzer UI
# alternatively, install the "requirements.txt" and run "streamlit run log_analyzer.py"
import os

print("\nThis code will install required packages if they are not already installed.")
print("It's recommended to run this script inside a virtual environment.")
input("Press Enter to continue...")

os.system("pip install -r requirements.txt")

try:
    os.system ("streamlit run log_analyzer.py")
except Exception as e:
    print(f"Failed to run Streamlit app: {e}")
    os.system("streamlit run scripts/log_analyzer.py")