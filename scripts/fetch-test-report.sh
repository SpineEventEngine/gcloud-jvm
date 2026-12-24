#!/usr/bin/env bash

# Copyright 2026 CodeMatters, Lda.
#
# Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
# except in compliance with the License. You may obtain a copy of the License at
#
# https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software distributed under
# the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
# either express or implied. See the License for the specific language governing permissions
# and limitations under the License.

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
gcs_properties="$script_dir/../gcs.properties"
bucket="$(sed -n 's/^artifacts\.bucket=//p' "$gcs_properties")"
folder="$(sed -n 's/^artifacts\.folder=//p' "$gcs_properties")"

BUILD_NAME="$2-$1" # Args: $1 = remote branch name, $2 = build number.

gsutil cp -r "gs://$bucket/$folder/$BUILD_NAME/test-reports.zip" "test-reports/$BUILD_NAME/report.zip"
unzip -aoq "test-reports/$BUILD_NAME/report.zip" -d "test-reports/$BUILD_NAME/"
rm "test-reports/$BUILD_NAME/report.zip"
open "test-reports/$BUILD_NAME"
