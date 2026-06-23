import os
import glob

replacements = {
    "background(DeepBlack)": "background(MaterialTheme.colorScheme.background)",
    "containerColor = DeepBlack": "containerColor = MaterialTheme.colorScheme.background",
    "background(CardDark)": "background(MaterialTheme.colorScheme.surface)",
    "containerColor = CardDark": "containerColor = MaterialTheme.colorScheme.surface",
    "color = DeepBlack": "color = MaterialTheme.colorScheme.background",
    "color = PureWhite": "color = MaterialTheme.colorScheme.onBackground",
    "tint = PureWhite": "tint = MaterialTheme.colorScheme.onBackground",
    "background(ElevatedDark)": "background(MaterialTheme.colorScheme.surfaceVariant)",
    "uncheckedTrackColor = ElevatedDark": "uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant",
    "background(if (isUser) PureWhite else CardDark)": "background(if (isUser) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface)",
    "color = if (isUser) DeepBlack else PureWhite": "color = if (isUser) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground"
}

def process_file(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()
        
    original = content
    for old, new in replacements.items():
        content = content.replace(old, new)
        
    if original != content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(content)
        print(f"Updated {filepath}")

search_dir = "app/src/main/kotlin/com/deepholistics/deepvitals/presentation/**/*.kt"
for filepath in glob.glob(search_dir, recursive=True):
    process_file(filepath)
