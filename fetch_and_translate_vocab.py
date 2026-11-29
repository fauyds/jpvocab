import urllib.request
import urllib.parse
import json
import os
import time

def translate_chunk_optimized(texts):
    if not texts:
        return []
    combined = " | ".join(texts)
    try:
        url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ru&dt=t&q=" + urllib.parse.quote(combined)
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
        with urllib.request.urlopen(req, timeout=15) as response:
            res = json.loads(response.read().decode("utf-8"))
            translated = "".join([part[0] for part in res[0]])
            parts = [t.strip() for t in translated.split("|")]
            if len(parts) == len(texts):
                return parts
            else:
                print(f"Count mismatch: Input {len(texts)}, Output {len(parts)}. Retrying in smaller sub-chunks.")
    except Exception as e:
        print(f"Optimized chunk translation error: {e}")

    # Fallback to smaller sub-chunks of 20
    results = []
    sub_size = 20
    for i in range(0, len(texts), sub_size):
        sub_chunk = texts[i:i+sub_size]
        sub_combined = " | ".join(sub_chunk)
        try:
            url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ru&dt=t&q=" + urllib.parse.quote(sub_combined)
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
            with urllib.request.urlopen(req, timeout=10) as response:
                res = json.loads(response.read().decode("utf-8"))
                translated = "".join([part[0] for part in res[0]])
                parts = [t.strip() for t in translated.split("|")]
                if len(parts) == len(sub_chunk):
                    results.extend(parts)
                    continue
        except Exception:
            pass
        
        # Absolute fallback: translate one by one
        for text in sub_chunk:
            try:
                url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ru&dt=t&q=" + urllib.parse.quote(text)
                req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
                with urllib.request.urlopen(req, timeout=5) as response:
                    res = json.loads(response.read().decode("utf-8"))
                    results.append("".join([part[0] for part in res[0]]).strip())
            except Exception:
                results.append(text)
    return results

def main():
    levels = [5, 4, 3, 2]
    all_words = []
    
    headers = {"User-Agent": "Mozilla/5.0"}
    
    for lvl in levels:
        print(f"Fetching Level N{lvl} words...")
        url = f"https://jlpt-vocab-api.vercel.app/api/words?level={lvl}&limit=2000"
        req = urllib.request.Request(url, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=15) as r:
                data = json.loads(r.read().decode("utf-8"))
                words_list = data.get("words", [])
                print(f"Fetched {len(words_list)} words for Level N{lvl}.")
                
                chunk_size = 100
                meanings = [w.get("meaning", "") for w in words_list]
                translated_meanings = []
                
                for i in range(0, len(meanings), chunk_size):
                    chunk = meanings[i:i+chunk_size]
                    print(f"Translating Level N{lvl} chunk {i//chunk_size + 1}/{(len(meanings)+chunk_size-1)//chunk_size}...")
                    translated_chunk = translate_chunk_optimized(chunk)
                    translated_meanings.extend(translated_chunk)
                    time.sleep(0.2)
                
                # Combine results
                for w, translation in zip(words_list, translated_meanings):
                    kanji = w.get("word", "")
                    kana = w.get("furigana", "")
                    if not kana:
                        kana = kanji  # Fallback if furigana is empty
                    
                    all_words.append((kanji, kana, translation, f"N{lvl}"))
                    
        except Exception as e:
            print(f"Error fetching/translating Level N{lvl}: {e}")
            
    assets_dir = "app/src/main/assets"
    os.makedirs(assets_dir, exist_ok=True)
    filepath = os.path.join(assets_dir, "vocabulary.tsv")
    
    print(f"Writing {len(all_words)} words to {filepath}...")
    with open(filepath, "w", encoding="utf-8") as f:
        for kanji, kana, russian, lvl in all_words:
            kanji = kanji.replace("\t", " ")
            kana = kana.replace("\t", " ")
            russian = russian.replace("\t", " ")
            f.write(f"{kanji}\t{kana}\t{russian}\t{lvl}\n")
            
    print("Done! Vocabulary successfully updated!")

if __name__ == "__main__":
    main()
