# Java to Mermaid UML Diagram Converter
# This script parses Java source files in a given project directory, extracts class information,
# and generates a Mermaid UML class diagram representation.
# This code was programmed by ChatGPT based on user requirements.
# The Prompt was: Schreibe einen python code welcher automatiseiert mein Java projekt als mermaid uml diagram abbilded. Der Code soll zuerst eine Liste aller Klassen und ihrer parameter und Funktionen erstellen, dann die beziehunngen erfassen und anschließlich das mmd erzeugen 
# usage in Terminal: python java_to_mermaid.py

import os
import re
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

SUMO_PACKAGE_PREFIXES = (
    "org.eclipse.sumo.libtraci.",
)

IMPORTANT_SUMO_CLASSES = {
    "Simulation",
    "StringVector",
    "TrafficLight",
    "TraCILogic",
    "TraCILogicVector",
    "TraCIPhase",
    "TraCIPhaseVector",
    "Vehicle",
    "TraCIPosition",
    "TraCINextTLSData",
    "TraCINextTLSVector",
}

CORE_REQUIRED_CLASSES = {"Main"}

class JavaClass:
    """Represents a Java class with its fields and methods"""
    def __init__(self, name: str, file_path: str):
        self.name = name
        self.file_path = file_path
        self.fields: List[str] = []
        self.methods: List[str] = []
        self.imports: List[str] = []
        self.is_static = False
        
    def add_field(self, field: str):
        self.fields.append(field)
    
    def add_method(self, method: str):
        self.methods.append(method)
    
    def add_import(self, import_stmt: str):
        self.imports.append(import_stmt)
    
    def __repr__(self):
        return f"JavaClass({self.name})"


class JavaParser:
    """Parses Java files and extracts class information"""
    
    def __init__(self, project_path: str):
        self.project_path = project_path
        self.classes: Dict[str, JavaClass] = {}
        self.external_classes: Set[str] = set()
        self.file_contents: Dict[str, str] = {}
        self.sumo_classes: Set[str] = set()
        
    def parse_project(self):
        """Parse all Java files in the project"""
        src_path = os.path.join(self.project_path, "src", "main", "java")
        if not os.path.exists(src_path):
            src_path = os.path.join(self.project_path, "src")
        
        if not os.path.exists(src_path):
            print(f"Warning: src directory not found at {src_path}")
            return
        
        for root, dirs, files in os.walk(src_path):
            for file in files:
                if file.endswith(".java"):
                    file_path = os.path.join(root, file)
                    self._parse_file(file_path)
    
    def _parse_file(self, file_path: str):
        """Parse a single Java file"""
        try:
            with open(file_path, 'r', encoding='utf-8') as f:
                content = f.read()
                self.file_contents[file_path] = content
        except Exception as e:
            print(f"Error reading {file_path}: {e}")
            return
        
        # Extract class name
        class_match = re.search(r'public\s+class\s+(\w+)', content)
        if not class_match:
            return
        
        class_name = class_match.group(1)
        java_class = JavaClass(class_name, file_path)
        
        # Extract imports
        imports = re.findall(r'import\s+([\w.]+);', content)
        for imp in imports:
            java_class.add_import(imp)
            # Extract external class names
            external_class = imp.split('.')[-1]
            if external_class and external_class[0].isupper():  # It's a class, not a package
                self.external_classes.add(external_class)
            if any(imp.startswith(prefix) for prefix in SUMO_PACKAGE_PREFIXES):
                if external_class in IMPORTANT_SUMO_CLASSES:
                    self.sumo_classes.add(external_class)
        
        # Extract class body only (everything between "public class Name {" and last "}")
        class_body_match = re.search(r'public\s+class\s+\w+\s*\{(.*)\}\s*$', content, re.DOTALL)
        if not class_body_match:
            return
        
        class_body = class_body_match.group(1)
        
        # Find all method bodies to exclude them from field extraction
        method_bodies = re.findall(r'\{[^{}]*\}|\{(?:[^{}]|(?:\{[^{}]*\}))*\}', class_body)
        
        # Remove method bodies from class_body for field extraction
        temp_body = class_body
        for method_body in method_bodies:
            temp_body = temp_body.replace(method_body, '')
        
        # Extract ONLY class-level fields (not local variables)
        field_lines = re.findall(r'^\s+(private|public|protected)?\s+(static)?\s+(final)?\s*([\w<>[\],]+?)\s+(\w+)(?:\s*=\s*[^;]+)?;', 
                                temp_body, re.MULTILINE)
        
        for field in field_lines:
            visibility = field[0] or 'package'
            is_static = field[1] is not None
            field_type = field[3].strip()
            field_name = field[4]
            
            # Skip constants (UPPER_CASE static final fields)
            # Skip return keywords and variable assignments in method bodies
            if is_static and field_name.isupper():
                continue
            if field_name in ['return', 'list', 'idsRaw', 'ids', 'allVehicles', 'vehiclesOnRoad', 'vehiclesOnLane', 'vehiclesOnRoute']:
                continue
            
            symbol = self._get_visibility_symbol(visibility)
            static_marker = "$" if is_static else ""
            java_class.add_field(f"{symbol}{field_name}{static_marker}: {field_type}")
        
        # Extract methods with return types
        method_pattern = r'^\s+(public|private|protected)?\s+(static)?\s*([\w<>[\],]+?)\s+(\w+)\s*\((.*?)\)\s*(?:throws\s+[\w., ]+)?\s*\{'
        methods = re.finditer(method_pattern, class_body, re.MULTILINE)
        seen_methods = set()
        
        for method in methods:
            visibility = method.group(1) or 'package'
            is_static = method.group(2) is not None
            return_type = method.group(3).strip()
            method_name = method.group(4)
            params = method.group(5)
            
            # Skip constructors and private methods
            if method_name == class_name or visibility == 'private':
                continue
            
            # Parse parameters
            param_list = self._parse_parameters(params)
            
            method_sig = f"{method_name}({param_list}){return_type}"
            if method_sig not in seen_methods:
                symbol = self._get_visibility_symbol(visibility)
                static_marker = "$" if is_static else ""
                java_class.add_method(f"{symbol}{method_name}{static_marker}({param_list}) {return_type}")
                seen_methods.add(method_sig)
        
        self.classes[class_name] = java_class
    
    def _get_visibility_symbol(self, visibility: str) -> str:
        """Convert visibility modifier to UML symbol"""
        visibility_map = {
            'public': '+',
            'private': '-',
            'protected': '#',
            'package': '~'
        }
        return visibility_map.get(visibility, '+')
    
    def _parse_parameters(self, params: str) -> str:
        """Parse method parameters and return simplified string"""
        if not params.strip():
            return ""
        
        # Remove whitespace and parse
        param_list = []
        parts = params.split(',')
        
        for part in parts:
            part = part.strip()
            if not part:
                continue
            
            # Extract parameter name and type
            tokens = part.split()
            if len(tokens) >= 2:
                param_name = tokens[-1]
                param_type = ' '.join(tokens[:-1])
                # Simplify generic types
                param_type = self._simplify_type(param_type)
                param_list.append(f"{param_name}: {param_type}")
        
        return ", ".join(param_list)
    
    def _simplify_type(self, type_str: str) -> str:
        """Simplify Java type names"""
        type_str = type_str.strip()
        
        # Handle generics
        if 'List' in type_str and '<' in type_str:
            match = re.search(r'List\s*<\s*(\w+)\s*>', type_str)
            if match:
                return f"List~{match.group(1)}~"
        
        # Remove package names
        if '.' in type_str:
            return type_str.split('.')[-1]
        
        return type_str

    def get_sumo_classes(self) -> Set[str]:
        """Return detected SUMO/TRACI classes limited to the important subset"""
        return set(sorted(self.sumo_classes))


class RelationshipExtractor:
    """Extracts relationships between classes"""
    
    def __init__(self, classes: Dict[str, JavaClass], external_classes: Set[str]):
        self.classes = classes
        self.relationships: List[Tuple[str, str, str]] = []
        # External SUMO/TRACI classes detected in the project (defaults to important list if none found)
        self.external_classes = set(external_classes) if external_classes else set(IMPORTANT_SUMO_CLASSES)
    
    def extract_relationships(self):
        """Extract relationships from class imports and fields"""
        for class_name, java_class in self.classes.items():
            # Check fields for relationships
            for field in java_class.fields:
                self._extract_from_field(class_name, field)
            
            # Check imports for direct relationships to external classes
            for imp in java_class.imports:
                self._extract_from_import(class_name, imp)
        
        return self.relationships
    
    def _extract_from_field(self, class_name: str, field: str):
        """Extract relationships from field declaration"""
        # Parse field: -fieldName: Type or +fieldName: Type
        match = re.search(r'[+\-#~]\w+\$?:\s*([\w<>~,]+)', field)
        if not match:
            return
        
        field_type = match.group(1)
        
        # Handle generic types like List~Vehicle~
        if '~' in field_type:
            inner_type = re.search(r'~(\w+)~', field_type)
            if inner_type:
                target_class = inner_type.group(1)
                if target_class in self.classes:
                    self._add_relationship(class_name, target_class, "uses")
        else:
            # Simple type
            if field_type in self.classes:
                self._add_relationship(class_name, field_type, "uses")
            elif field_type in self.external_classes:
                self._add_relationship(class_name, field_type, "uses")
    
    def _extract_from_import(self, class_name: str, import_stmt: str):
        """Extract relationships from imports"""
        # Extract class name from import
        imported_class = import_stmt.split('.')[-1]
        
        # Add relationships to known external classes
        if imported_class in self.external_classes:
            self._add_relationship(class_name, imported_class, "uses")
        elif imported_class in self.classes and imported_class != class_name:
            self._add_relationship(class_name, imported_class, "uses")
    
    def _add_relationship(self, source: str, target: str, rel_type: str):
        """Add a relationship if not already present"""
        relationship = (source, target, rel_type)
        if relationship not in self.relationships:
            self.relationships.append(relationship)


def filter_used_classes(
    classes: Dict[str, JavaClass],
    relationships: List[Tuple[str, str, str]],
    file_contents: Dict[str, str],
    external_classes: Set[str],
    required_classes: Optional[Set[str]] = None,
) -> Tuple[Dict[str, JavaClass], List[Tuple[str, str, str]], Set[str]]:
    """Filter classes to only those that are referenced within the main sources."""

    required = set(required_classes or set())
    used_classes: Set[str] = set(required)

    # Build lookup from file path to declared class names (handles inner classes conservatively)
    file_to_classes: Dict[str, List[str]] = {}
    for class_name, java_class in classes.items():
        file_to_classes.setdefault(java_class.file_path, []).append(class_name)

    # Classes appearing in explicit relationships are definitely used
    for source, target, _ in relationships:
        used_classes.add(source)
        if target in classes:
            used_classes.add(target)

    # Regex cache for class name occurrences
    pattern_cache: Dict[str, re.Pattern] = {
        class_name: re.compile(rf"\b{re.escape(class_name)}\b")
        for class_name in classes.keys()
    }

    for class_name, java_class in classes.items():
        pattern = pattern_cache[class_name]
        for other_path, content in file_contents.items():
            if other_path == java_class.file_path:
                continue
            if pattern.search(content):
                used_classes.add(class_name)
                for referencing_class in file_to_classes.get(other_path, []):
                    used_classes.add(referencing_class)
                break

    if not used_classes:
        used_classes = set(classes.keys())

    filtered_classes = {name: cls for name, cls in classes.items() if name in used_classes}
    filtered_relationships = [
        rel
        for rel in relationships
        if rel[0] in filtered_classes and (rel[1] in filtered_classes or rel[1] in external_classes)
    ]

    return filtered_classes, filtered_relationships, used_classes


class MermaidGenerator:
    """Generates Mermaid class diagram from parsed Java classes"""
    
    def __init__(self, classes: Dict[str, JavaClass], relationships: List[Tuple[str, str, str]], external_classes: Set[str]):
        self.classes = classes
        self.relationships = relationships
        self.external_classes = set(external_classes)
    
    def generate(self) -> str:
        """Generate Mermaid diagram code"""
        lines = [""]
        lines.append("classDiagram")
        lines.append("    direction TB")
        lines.append("")
        
        # Add external classes
        for ext_class in sorted(self.external_classes):
            if any(rel[0] == ext_class or rel[1] == ext_class for rel in self.relationships):
                lines.append(f"    class {ext_class} {{")
                lines.append(f"        <<external>>")
                lines.append(f"    }}")
                lines.append("")
        
        # Add class definitions
        for class_name in sorted(self.classes.keys()):
            java_class = self.classes[class_name]
            lines.append(f"    class {class_name} {{")
            
            # Add fields
            for field in java_class.fields:
                lines.append(f"        {field}")
            
            # Add methods
            for method in java_class.methods:
                lines.append(f"        {method}")
            
            lines.append("    }")
            lines.append("")
        
        # Add relationships
        if self.relationships:
            lines.append("    %% ===== BEZIEHUNGEN =====")
            for source, target, rel_type in sorted(set(self.relationships)):
                lines.append(f"    {source} --> {target} : {rel_type}")
        
        lines.append("")
        
        return "\n".join(lines)
    
    def save_to_file(self, output_path: str):
        """Save generated diagram to file"""
        diagram = self.generate()
        try:
            with open(output_path, 'w', encoding='utf-8') as f:
                f.write(diagram)
            print(f"[OK] Mermaid diagram saved to: {output_path}")
            print(f"     Classes found: {len(self.classes)}")
            print(f"     Relationships found: {len(set(self.relationships))}")
        except Exception as e:
            print(f"Error writing to {output_path}: {e}")


def main():
    """Main function to orchestrate the conversion"""
    # Projektpfad dynamisch: aktuelles Arbeitsverzeichnis (Root des Maven-Projekts)
    project_path = os.getcwd()

    print("=" * 60)
    print("Java to Mermaid UML Diagram Generator")
    print("=" * 60)
    print(f"\nProject path: {project_path}\n")

    # Step 1: Parse Java files
    print("[1/4] Parsing Java files...")
    parser = JavaParser(project_path)
    parser.parse_project()
    print(f"      Found {len(parser.classes)} classes")
    for class_name in sorted(parser.classes.keys()):
        java_class = parser.classes[class_name]
        print(f"      - {class_name}: {len(java_class.fields)} fields, {len(java_class.methods)} methods")

    # Step 2: Extract relationships
    print("\n[2/4] Extracting relationships...")
    sumo_classes = parser.get_sumo_classes()
    extractor = RelationshipExtractor(parser.classes, sumo_classes)
    relationships = extractor.extract_relationships()
    print(f"      Found {len(set(relationships))} unique relationships")
    for source, target, rel_type in sorted(set(relationships)):
        print(f"      - {source} --> {target} ({rel_type})")

    # Step 3: Filter to used classes only and always include gui classes
    print("\n[3/4] Filtering diagram content (main + used classes only, plus all gui classes)...")
    gui_dir = os.path.join(parser.project_path, "src", "main", "java", "gui")
    gui_classes = set()
    for class_name, java_class in parser.classes.items():
        if java_class.file_path.startswith(gui_dir):
            gui_classes.add(class_name)

    required_classes = set(CORE_REQUIRED_CLASSES) | gui_classes
    filtered_classes, filtered_relationships, _ = filter_used_classes(
        parser.classes,
        relationships,
        parser.file_contents,
        sumo_classes,
        required_classes,
    )
    print(
        f"      Keeping {len(filtered_classes)} classes and {len(set(filtered_relationships))} relationships after filtering (including all gui classes)"
    )
    generator = MermaidGenerator(filtered_classes, filtered_relationships, sumo_classes)

    # Step 4: Save to file in UmlDiagram folder at project root
    print("\n[4/4] Saving diagram...")

    uml_dir = os.path.join(project_path, "UmlDiagram")
    os.makedirs(uml_dir, exist_ok=True)  # Ordner anlegen, falls er nicht existiert

    output_path = os.path.join(uml_dir, "classUML_auto.mmd")
    generator.save_to_file(output_path)

    print("\n" + "=" * 60)
    print("Conversion completed successfully!")
    print("=" * 60)

    # Display generated diagram preview
    print("\nGenerated Mermaid diagram (first 50 lines):")
    print("-" * 60)
    diagram = generator.generate()
    lines = diagram.split('\n')
    for line in lines[:50]:
        print(line)
    if len(lines) > 50:
        print(f"... ({len(lines) - 50} more lines)")


if __name__ == "__main__":
    main()
